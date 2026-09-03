package com.holos.provider.telephony;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.operations.Contact;
import com.holos.operations.ContactConsentStatus;
import com.holos.operations.ContactRepository;
import com.holos.operations.DncStatus;
import com.holos.provider.sms.SmsDelivery;
import com.holos.provider.sms.SmsDeliveryService;
import com.holos.provider.sms.SmsMessage;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.multipart.MultipartFile;
import static com.holos.provider.telephony.DltWorkspaceDtos.*;

@Service
public class DltWorkspaceService {
    private static final Set<String> TYPES = Set.of("SENDER", "TEMPLATE");
    private static final Set<String> STATUS_ACTIONS = Set.of("SUBMIT", "APPROVE", "REJECT", "RESUBMIT");
    private static final Pattern VARIABLE = Pattern.compile("\\{([A-Za-z][A-Za-z0-9_]{0,39})}");
    private static final Pattern DLT_VARIABLE = Pattern.compile("\\{#var#}");
    private static final String GSM = "@£$¥èéùìòÇ\nØø\rÅåΔ_ΦΓΛΩΠΨΣΘΞÆæßÉ !\"#¤%&'()*+,-./0123456789:;<=>?¡ABCDEFGHIJKLMNOPQRSTUVWXYZÄÖÑÜ§¿abcdefghijklmnopqrstuvwxyzäöñüà^{}\\[~]|€";
    private static final int MAX_EVIDENCE = 2 * 1024 * 1024;
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final EncryptedCredentialConverter encryption = new EncryptedCredentialConverter();
    private final TenantDltRegistrationService registrations;
    private final TenantDltRegistrationRepository registrationRepository;
    private final ContactRepository contacts;
    private final SmsDeliveryService deliveries;

    public DltWorkspaceService(JdbcTemplate jdbc, ObjectMapper mapper, TenantDltRegistrationService registrations,
                               TenantDltRegistrationRepository registrationRepository, ContactRepository contacts,
                               SmsDeliveryService deliveries) {
        this.jdbc = jdbc; this.mapper = mapper; this.registrations = registrations;
        this.registrationRepository = registrationRepository; this.contacts = contacts; this.deliveries = deliveries;
    }

    @Transactional
    public TenantDltRegistrationResponse importExisting(String tenant, ImportRequest input, String actor) {
        require(input.confirmed(), "Explicit confirmation is required to import external approvals");
        if (input.dltPlatform() == null) throw new IllegalArgumentException("DLT platform is required");
        if (blank(input.principalEntityId()) || blank(input.senderId()) || blank(input.templateId()) || blank(input.templateText()))
            throw new IllegalArgumentException("Principal Entity, sender, template id and template text are required");
        clean(input.companyName(), 180, "Company name");
        clean(input.gstNumber(), 30, "GST number");
        clean(input.panNumber(), 20, "PAN number");
        clean(input.authorizedSignatoryName(), 120, "Authorized signatory");
        clean(input.principalEntityId(), 120, "Principal Entity id");
        clean(input.templateId(), 120, "Template id");
        if (input.templateText().length() > 2000) throw new IllegalArgumentException("Template text is limited to 2,000 characters");
        validateSender(input.senderId());
        TenantDltRegistration registration = registrations.importApproved(tenant, input.dltPlatform(), input.companyName(),
                input.gstNumber(), input.panNumber(), input.authorizedSignatoryName(), input.principalEntityId(),
                input.senderId(), input.templateId(), input.templateText());
        createResource(tenant, "SENDER", new ResourceRequest(input.senderId(), input.senderId(), null,
                input.provider() == null ? null : input.provider().name(), null, null, List.of(), list(input.agentIds()), null), actor);
        Resource template = createResource(tenant, "TEMPLATE", new ResourceRequest(input.templateId(), input.senderId(),
                input.templateId(), input.provider() == null ? null : input.provider().name(), input.category(),
                input.templateText(), variables(input.templateText()), list(input.agentIds()), null), actor);
        approveImported(tenant, template.id(), input.templateId(), actor);
        jdbc.update("UPDATE dlt_workspace_resource SET external_id=?,status='APPROVED',decided_at=?,updated_at=?,revision=revision+1 WHERE tenant_id=? AND resource_type='SENDER' AND sender_id=?",
                input.senderId(), timestamp(), timestamp(), tenant, input.senderId());
        if (input.activate()) registration = registrations.activate(tenant, input.provider(), null, null, null, null);
        audit(tenant, "REGISTRATION_IMPORTED", "REGISTRATION", null, null, registration.getStatus().name(), actor,
                "Existing DLT approvals imported after explicit confirmation.");
        return TenantDltRegistrationResponse.from(registration);
    }

    public Draft draft(String tenant) {
        var rows = jdbc.query("SELECT * FROM dlt_workspace_draft WHERE tenant_id=?", (rs, n) -> new Draft(
                readMap(rs.getString("draft_json")), rs.getLong("revision"), rs.getString("updated_by"), instant(rs, "updated_at")), tenant);
        return rows.isEmpty() ? new Draft(Map.of(), 0, null, null) : rows.getFirst();
    }

    @Transactional
    public Draft saveDraft(String tenant, DraftRequest input, String actor) {
        Map<String, Object> values = input.values() == null ? Map.of() : input.values();
        String encoded = json(values);
        if (values.size() > 40 || encoded.length() > 16000) throw new IllegalArgumentException("Draft is limited to 40 fields and 16,000 characters");
        if (values.keySet().stream().anyMatch(key -> key == null || !key.matches("[A-Za-z][A-Za-z0-9_]{0,59}") || key.toLowerCase().matches(".*(secret|token|password|key).*")))
            throw new IllegalArgumentException("Draft fields must use safe names and must not contain credentials");
        long expected = input.expectedRevision() == null ? 0 : input.expectedRevision();
        int updated;
        if (expected == 0) {
            updated = jdbc.update("INSERT INTO dlt_workspace_draft(tenant_id,draft_json,updated_by,updated_at,revision) SELECT ?,?,?,?,1 WHERE NOT EXISTS (SELECT 1 FROM dlt_workspace_draft WHERE tenant_id=?)",
                    tenant, encoded, actor, timestamp(), tenant);
        } else {
            updated = jdbc.update("UPDATE dlt_workspace_draft SET draft_json=?,updated_by=?,updated_at=?,revision=revision+1 WHERE tenant_id=? AND revision=?",
                    encoded, actor, timestamp(), tenant, expected);
        }
        if (updated != 1) throw new OptimisticLockingFailureException("Draft changed elsewhere. Reload before saving again.");
        audit(tenant, "DRAFT_SAVED", "DRAFT", tenant, null, "DRAFT", actor, "Registration draft saved.");
        return draft(tenant);
    }

    public List<Resource> resources(String tenant, String type) {
        String normalized = normalizeType(type);
        return jdbc.query("SELECT * FROM dlt_workspace_resource WHERE tenant_id=? AND resource_type=? ORDER BY updated_at DESC",
                this::resource, tenant, normalized);
    }

    @Transactional
    public Resource createResource(String tenant, String type, ResourceRequest input, String actor) {
        String normalized = normalizeType(type), id = "dlt_" + UUID.randomUUID(), name = clean(input.name(), 200, "Name");
        if (normalized.equals("SENDER")) validateSender(input.senderId());
        if (normalized.equals("TEMPLATE")) {
            validateSender(input.senderId());
            if (blank(input.contentText())) throw new IllegalArgumentException("Template text is required");
            if (input.contentText().length() > 2000) throw new IllegalArgumentException("Template text is limited to 2,000 characters");
        }
        Instant now = Instant.now();
        jdbc.update("INSERT INTO dlt_workspace_resource(id,tenant_id,resource_type,name,status,sender_id,external_id,provider,category,content_text,variables_json,agent_ids_json,created_at,updated_at,revision) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                id, tenant, normalized, name, "DRAFT", empty(input.senderId()), empty(input.externalId()), empty(input.provider()),
                empty(input.category()), empty(input.contentText()), json(normalized.equals("TEMPLATE") ? variables(input.contentText()) : List.of()), json(list(input.agentIds())), Timestamp.from(now), Timestamp.from(now));
        audit(tenant, normalized + "_CREATED", normalized, id, null, "DRAFT", actor, normalized.toLowerCase() + " created.");
        return requireResource(tenant, id);
    }

    @Transactional
    public Resource updateResource(String tenant, String type, String id, ResourceRequest input, String actor) {
        Resource current = requireResource(tenant, normalizeType(type), id);
        if (!Set.of("DRAFT", "REJECTED").contains(current.status())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only draft or rejected resources can be edited");
        long expected = input.expectedRevision() == null ? -1 : input.expectedRevision();
        if (expected != current.revision()) throw new OptimisticLockingFailureException("Resource changed elsewhere. Reload it before saving.");
        String name = clean(input.name(), 200, "Name"), sender = empty(input.senderId());
        validateSender(sender);
        if (current.resourceType().equals("TEMPLATE") && blank(input.contentText())) throw new IllegalArgumentException("Template text is required");
        int updated = jdbc.update("UPDATE dlt_workspace_resource SET name=?,sender_id=?,external_id=?,provider=?,category=?,content_text=?,variables_json=?,agent_ids_json=?,updated_at=?,revision=revision+1 WHERE tenant_id=? AND id=? AND revision=?",
                name, sender, empty(input.externalId()), empty(input.provider()), empty(input.category()), empty(input.contentText()),
                json(current.resourceType().equals("TEMPLATE") ? variables(input.contentText()) : List.of()), json(list(input.agentIds())), timestamp(), tenant, id, expected);
        if (updated != 1) throw new OptimisticLockingFailureException("Resource changed elsewhere. Reload it before saving.");
        audit(tenant, current.resourceType() + "_UPDATED", current.resourceType(), id, current.status(), current.status(), actor, "Configuration updated.");
        return requireResource(tenant, id);
    }

    @Transactional
    public Resource transition(String tenant, String type, String id, TransitionRequest input, String actor) {
        Resource current = requireResource(tenant, normalizeType(type), id);
        String action = input.action() == null ? "" : input.action().toUpperCase();
        if (!STATUS_ACTIONS.contains(action)) throw new IllegalArgumentException("Action must be SUBMIT, APPROVE, REJECT, or RESUBMIT");
        require(input.confirmed(), "Explicit confirmation is required for status changes");
        if (input.expectedRevision() == null || input.expectedRevision() != current.revision())
            throw new OptimisticLockingFailureException("Resource changed elsewhere. Reload before changing its status.");
        String next = switch (action) {
            case "SUBMIT" -> requireStatus(current.status(), "DRAFT", "SUBMITTED");
            case "RESUBMIT" -> requireStatus(current.status(), "REJECTED", "SUBMITTED");
            case "APPROVE" -> requireStatus(current.status(), "SUBMITTED", "APPROVED");
            case "REJECT" -> requireStatus(current.status(), "SUBMITTED", "REJECTED");
            default -> throw new IllegalStateException();
        };
        if (action.equals("REJECT") && blank(input.rejectionReason())) throw new IllegalArgumentException("A rejection reason is required");
        if (action.equals("APPROVE") && blank(input.externalId()) && blank(current.externalId())) throw new IllegalArgumentException("The DLT platform's approved id is required");
        Instant now = Instant.now();
        int count = jdbc.update("UPDATE dlt_workspace_resource SET status=?,external_id=?,rejection_reason=?,submitted_at=?,decided_at=?,updated_at=?,revision=revision+1 WHERE tenant_id=? AND id=? AND revision=?",
                next, first(input.externalId(), current.externalId()), action.equals("REJECT") ? input.rejectionReason() : null,
                Set.of("SUBMIT", "RESUBMIT").contains(action) ? Timestamp.from(now) : current.submittedAt() == null ? null : Timestamp.from(current.submittedAt()),
                Set.of("APPROVE", "REJECT").contains(action) ? Timestamp.from(now) : null, Timestamp.from(now), tenant, id, current.revision());
        if (count != 1) throw new OptimisticLockingFailureException("Resource changed elsewhere. Reload before changing its status.");
        audit(tenant, current.resourceType() + "_" + action, current.resourceType(), id, current.status(), next, actor,
                action.equals("REJECT") ? "Rejected by the DLT platform; reason recorded." : "Status changed after explicit confirmation.");
        return requireResource(tenant, id);
    }

    public List<Evidence> evidence(String tenant) {
        return jdbc.query("SELECT id,step_key,file_name,media_type,byte_size,sha256,uploaded_by,uploaded_at FROM dlt_workspace_evidence WHERE tenant_id=? ORDER BY uploaded_at DESC",
                (rs, n) -> new Evidence(rs.getString("id"), rs.getString("step_key"), rs.getString("file_name"), rs.getString("media_type"), rs.getLong("byte_size"), rs.getString("sha256"), rs.getString("uploaded_by"), instant(rs, "uploaded_at")), tenant);
    }

    @Transactional
    public Evidence upload(String tenant, String stepKey, MultipartFile file, String actor) {
        try {
            String step = clean(stepKey, 40, "Step");
            if (file == null || file.isEmpty() || file.getSize() > MAX_EVIDENCE) throw new IllegalArgumentException("Evidence must contain 1 byte to 2 MB");
            byte[] bytes = file.getBytes(); String type = sniff(bytes);
            String claimed = file.getContentType();
            if (claimed != null && !claimed.equals("application/octet-stream") && !claimed.equals(type)) throw new IllegalArgumentException("Evidence content does not match its declared media type");
            String id = "evi_" + UUID.randomUUID(), name = safeFileName(file.getOriginalFilename());
            EncryptedCredentialConverter.ensureConfigured();
            jdbc.update("INSERT INTO dlt_workspace_evidence(id,tenant_id,step_key,file_name,media_type,byte_size,sha256,encrypted_content,uploaded_by,uploaded_at) VALUES(?,?,?,?,?,?,?,?,?,?)",
                    id, tenant, step, name, type, bytes.length, sha(bytes), encryption.convertToDatabaseColumn(Base64.getEncoder().encodeToString(bytes)), actor, timestamp());
            audit(tenant, "EVIDENCE_UPLOADED", "EVIDENCE", id, null, "STORED", actor, "Evidence uploaded; content encrypted at rest.");
            return evidence(tenant).stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
        } catch (java.io.IOException exception) { throw new IllegalArgumentException("Evidence could not be read", exception); }
    }

    @Transactional
    public EvidenceDownload download(String tenant, String id, String actor) {
        var rows = jdbc.query("SELECT * FROM dlt_workspace_evidence WHERE tenant_id=? AND id=?", (rs, n) -> new EvidenceDownload(
                rs.getString("file_name"), rs.getString("media_type"), Base64.getDecoder().decode(encryption.convertToEntityAttribute(rs.getString("encrypted_content")))), tenant, id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Evidence not found");
        audit(tenant, "EVIDENCE_DOWNLOADED", "EVIDENCE", id, "STORED", "STORED", actor,
                "Evidence downloaded through an authorized tenant-admin request.");
        return rows.getFirst();
    }
    public record EvidenceDownload(String fileName, String mediaType, byte[] bytes) { }

    public List<Reminder> reminders(String tenant) {
        return jdbc.query("SELECT * FROM dlt_workspace_reminder WHERE tenant_id=? ORDER BY scheduled_for ASC", (rs, n) -> new Reminder(
                rs.getString("id"), rs.getString("step_key"), instant(rs, "scheduled_for"), rs.getString("note"), rs.getString("status"),
                rs.getString("created_by"), instant(rs, "created_at"), instantNullable(rs, "completed_at")), tenant);
    }

    @Transactional
    public Reminder addReminder(String tenant, ReminderRequest request, String actor) {
        if (request.scheduledFor() == null || request.scheduledFor().isBefore(Instant.now().minusSeconds(60))) throw new IllegalArgumentException("Reminder must be scheduled in the future");
        String id = "rem_" + UUID.randomUUID();
        jdbc.update("INSERT INTO dlt_workspace_reminder(id,tenant_id,step_key,scheduled_for,note,status,created_by,created_at) VALUES(?,?,?,?,?,'PENDING',?,?)",
                id, tenant, clean(request.stepKey(), 40, "Step"), Timestamp.from(request.scheduledFor()), empty(request.note()), actor, timestamp());
        audit(tenant, "REMINDER_CREATED", "REMINDER", id, null, "PENDING", actor, "Approval reminder scheduled.");
        return reminders(tenant).stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
    }

    @Transactional
    public Reminder completeReminder(String tenant, String id, String actor) {
        int count = jdbc.update("UPDATE dlt_workspace_reminder SET status='COMPLETED',completed_at=? WHERE tenant_id=? AND id=? AND status='PENDING'", timestamp(), tenant, id);
        if (count != 1) throw new ResponseStatusException(HttpStatus.CONFLICT, "Reminder was not found or is already completed");
        audit(tenant, "REMINDER_COMPLETED", "REMINDER", id, "PENDING", "COMPLETED", actor, "Reminder completed.");
        return reminders(tenant).stream().filter(x -> x.id().equals(id)).findFirst().orElseThrow();
    }

    public Preview preview(String tenant, PreviewRequest input) {
        Resource template = requireTemplate(tenant, input.templateId());
        Map<String, String> supplied = input.variables() == null ? Map.of() : input.variables();
        if (supplied.size() > 40 || supplied.entrySet().stream().anyMatch(entry -> entry.getKey() == null
                || !entry.getKey().matches("[A-Za-z][A-Za-z0-9_]{0,39}") || entry.getValue() == null
                || entry.getValue().length() > 500 || entry.getValue().chars().anyMatch(Character::isISOControl)))
            throw new IllegalArgumentException("Template variables are limited to 40 safe values of 500 characters each");
        List<String> missing = template.variables().stream().filter(key -> !supplied.containsKey(key)).toList();
        String rendered = template.contentText();
        for (String key : template.variables()) rendered = rendered.replace("{" + key + "}", supplied.getOrDefault(key, "{" + key + "}"));
        for (String key : template.variables()) {
            if (!key.matches("var[0-9]+")) continue;
            rendered = DLT_VARIABLE.matcher(rendered).replaceFirst(Matcher.quoteReplacement(
                    supplied.getOrDefault(key, "{#var#}")));
        }
        boolean gsm = rendered.chars().allMatch(c -> GSM.indexOf(c) >= 0);
        int single = gsm ? 160 : 70, concat = gsm ? 153 : 67;
        int segments = rendered.length() <= single ? 1 : Math.max(1, (rendered.length() + concat - 1) / concat);
        List<String> warnings = new ArrayList<>();
        if (!missing.isEmpty()) warnings.add("Supply every declared variable before sending.");
        if (segments > 1) warnings.add("This message uses " + segments + " billable SMS segments.");
        if (!gsm) warnings.add("Unicode encoding reduces the per-segment character limit.");
        if (rendered.contains("\n") || rendered.contains("\r")) warnings.add("Line breaks can differ from the approved DLT template.");
        return new Preview(rendered, gsm ? "GSM-7" : "UCS-2", rendered.length(), segments, missing,
                template.status().equals("APPROVED") && missing.isEmpty(), warnings);
    }

    public Readiness readiness(String tenant, ReadinessRequest input) {
        List<Check> checks = new ArrayList<>();
        Preview preview;
        try { preview = preview(tenant, new PreviewRequest(input.templateId(), input.variables())); }
        catch (RuntimeException ex) { preview = new Preview("", "UNKNOWN", 0, 0, List.of(), false, List.of()); checks.add(new Check("template", false, ex.getMessage())); return new Readiness(false, checks, preview); }
        Resource template = requireTemplate(tenant, input.templateId());
        checks.add(new Check("registration", registrationRepository.findByTenantId(tenant).map(r -> r.getStatus() == DltRegistrationStatus.ACTIVE).orElse(false), "DLT registration must be active."));
        checks.add(new Check("template", template.status().equals("APPROVED"), "Template must be approved by the DLT platform."));
        checks.add(new Check("variables", preview.missingVariables().isEmpty(), "All declared variables must have values."));
        Contact contact = contacts.findByTenantIdAndPhoneNumber(tenant, input.toPhoneNumber()).orElse(null);
        checks.add(new Check("contact", contact != null, "The test recipient must exist in Contacts."));
        checks.add(new Check("consent", contact != null && contact.getConsentStatus() == ContactConsentStatus.CONSENTED, "Recorded consent is required for a controlled test SMS."));
        checks.add(new Check("dnc", contact != null && contact.getDncStatus() != DncStatus.BLOCKED, "The recipient must not be on the DNC registry."));
        return new Readiness(checks.stream().allMatch(Check::passed), checks, preview);
    }

    @Transactional
    public SmsDelivery testSend(String tenant, TestSendRequest input, String actor) {
        require(input.confirmed(), "Explicit confirmation is required before sending a test SMS");
        Readiness readiness = readiness(tenant, new ReadinessRequest(input.toPhoneNumber(), input.templateId(), input.variables()));
        if (!readiness.ready()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Readiness checks failed; no SMS was sent");
        Resource template = requireTemplate(tenant, input.templateId());
        TenantDltRegistration registration = registrationRepository.findByTenantId(tenant).orElseThrow();
        SmsMessage message = new SmsMessage(tenant, input.toPhoneNumber(), readiness.preview().renderedText(),
                template.senderId(), registration.getPrincipalEntityId(), template.externalId());
        SmsDelivery delivery = deliveries.send(tenant, message, "DLT_TEST", null);
        audit(tenant, "TEST_SMS_SENT", "TEMPLATE", template.id(), template.status(), template.status(), actor,
                "Controlled test SMS submitted to the delivery ledger as " + delivery.getDeliveryId() + ".");
        return delivery;
    }

    public List<Audit> audit(String tenant) {
        return jdbc.query("SELECT * FROM dlt_workspace_audit WHERE tenant_id=? ORDER BY occurred_at DESC LIMIT 500", (rs, n) -> new Audit(
                rs.getString("id"), rs.getString("action"), rs.getString("resource_type"), rs.getString("resource_id"),
                rs.getString("previous_status"), rs.getString("new_status"), rs.getString("actor"), rs.getString("summary"), instant(rs, "occurred_at")), tenant);
    }

    private void approveImported(String tenant, String id, String externalId, String actor) {
        Resource draft = requireResource(tenant, id);
        transition(tenant, draft.resourceType(), id, new TransitionRequest("SUBMIT", null, null, true, draft.revision()), actor);
        Resource submitted = requireResource(tenant, id);
        transition(tenant, submitted.resourceType(), id, new TransitionRequest("APPROVE", externalId, null, true, submitted.revision()), actor);
    }
    private Resource requireTemplate(String tenant, String id) {
        Resource resource = requireResource(tenant, id);
        if (!resource.resourceType().equals("TEMPLATE")) throw new IllegalArgumentException("Selected resource is not a template");
        return resource;
    }
    private Resource requireResource(String tenant, String id) {
        var rows = jdbc.query("SELECT * FROM dlt_workspace_resource WHERE tenant_id=? AND id=?", this::resource, tenant, id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "DLT resource not found");
        return rows.getFirst();
    }
    private Resource requireResource(String tenant, String type, String id) {
        Resource resource = requireResource(tenant, id);
        if (!resource.resourceType().equals(type))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "DLT resource not found for the requested type");
        return resource;
    }
    private Resource resource(ResultSet rs, int n) throws SQLException {
        String content = rs.getString("content_text");
        List<String> declaredVariables = readList(rs.getString("variables_json"));
        if ("TEMPLATE".equals(rs.getString("resource_type")) && declaredVariables.isEmpty() && !blank(content))
            declaredVariables = variables(content);
        return new Resource(rs.getString("id"), rs.getString("resource_type"), rs.getString("name"), rs.getString("status"),
                rs.getString("sender_id"), rs.getString("external_id"), rs.getString("provider"), rs.getString("category"),
                content, declaredVariables, readList(rs.getString("agent_ids_json")),
                rs.getString("rejection_reason"), instantNullable(rs, "submitted_at"), instantNullable(rs, "decided_at"),
                instant(rs, "created_at"), instant(rs, "updated_at"), rs.getLong("revision"));
    }
    private void audit(String tenant, String action, String type, String id, String before, String after, String actor, String summary) {
        jdbc.update("INSERT INTO dlt_workspace_audit(id,tenant_id,action,resource_type,resource_id,previous_status,new_status,actor,summary,occurred_at) VALUES(?,?,?,?,?,?,?,?,?,?)",
                "aud_" + UUID.randomUUID(), tenant, action, type, id, before, after, actor, summary, timestamp());
    }
    private String normalizeType(String type) { String value = type == null ? "" : type.toUpperCase(); if (!TYPES.contains(value)) throw new IllegalArgumentException("Resource type must be SENDER or TEMPLATE"); return value; }
    private String requireStatus(String actual, String required, String next) { if (!actual.equals(required)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Action requires status " + required); return next; }
    private void validateSender(String sender) { if (sender == null || !sender.matches("[A-Za-z0-9]{6}")) throw new IllegalArgumentException("Sender id must contain exactly six letters or digits"); }
    private String clean(String value, int max, String label) { if (blank(value) || value.length() > max || value.chars().anyMatch(Character::isISOControl)) throw new IllegalArgumentException(label + " is required and limited to " + max + " characters"); return value.trim(); }
    private boolean blank(String v) { return v == null || v.isBlank(); }
    private String empty(String v) { return blank(v) ? null : v.trim(); }
    private String first(String a, String b) { return blank(a) ? b : a.trim(); }
    private void require(boolean value, String message) { if (!value) throw new IllegalArgumentException(message); }
    private List<String> list(List<String> value) { return value == null ? List.of() : value.stream().filter(x -> x != null && x.matches("[A-Za-z0-9._:-]{1,120}")).distinct().limit(100).toList(); }
    private List<String> variables(String text) { List<String> found = new ArrayList<>(); Matcher m = VARIABLE.matcher(text); while (m.find() && found.size() < 40) if (!found.contains(m.group(1))) found.add(m.group(1)); Matcher legacy = DLT_VARIABLE.matcher(text); int index = 1; while (legacy.find() && found.size() < 40) { while (found.contains("var" + index)) index++; found.add("var" + index++); } return found; }
    private String json(Object value) { try { return mapper.writeValueAsString(value); } catch (Exception e) { throw new IllegalArgumentException("Invalid structured value"); } }
    private List<String> readList(String json) { try { return mapper.readValue(json, new TypeReference<List<String>>() {}); } catch (Exception e) { return List.of(); } }
    private Map<String, Object> readMap(String json) { try { return mapper.readValue(json, new TypeReference<Map<String, Object>>() {}); } catch (Exception e) { return Map.of(); } }
    private Timestamp timestamp() { return Timestamp.from(Instant.now()); }
    private Instant instant(ResultSet rs, String column) throws SQLException { return rs.getTimestamp(column).toInstant(); }
    private Instant instantNullable(ResultSet rs, String column) throws SQLException { Timestamp value = rs.getTimestamp(column); return value == null ? null : value.toInstant(); }
    private String sha(byte[] bytes) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); } catch (Exception e) { throw new IllegalStateException(e); } }
    private String safeFileName(String value) { String name = value == null ? "evidence" : value.replaceAll("[^A-Za-z0-9._ -]", "_").trim(); if (name.isBlank()) name = "evidence"; return name.substring(0, Math.min(180, name.length())); }
    private String sniff(byte[] bytes) { if (bytes.length > 4 && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F') return "application/pdf"; if (bytes.length > 8 && bytes[0] == (byte) 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G') return "image/png"; if (bytes.length > 3 && bytes[0] == (byte) 0xff && bytes[1] == (byte) 0xd8 && bytes[2] == (byte) 0xff) return "image/jpeg"; throw new IllegalArgumentException("Evidence must be a PDF, PNG, or JPEG file"); }
}
