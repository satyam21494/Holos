package com.holos.provider.sms;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.holos.events.DomainEvent;
import com.holos.events.EventPublisher;
import com.holos.operations.Contact;
import com.holos.operations.ContactConsentStatus;
import com.holos.operations.ContactRepository;
import com.holos.operations.DncStatus;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SmsWorkflowService {
    private static final Pattern VARIABLE = Pattern.compile("\\{\\{([a-zA-Z0-9_.-]+)}}");
    private final SmsWorkflowRepository workflows; private final SmsWorkflowExecutionRepository executions; private final SmsDeliveryService deliveries;
    private final ContactRepository contacts; private final ObjectMapper mapper; private final EventPublisher events;
    public SmsWorkflowService(SmsWorkflowRepository workflows, SmsWorkflowExecutionRepository executions, SmsDeliveryService deliveries,
                              ContactRepository contacts, ObjectMapper mapper, EventPublisher events) { this.workflows = workflows; this.executions = executions; this.deliveries = deliveries; this.contacts = contacts; this.mapper = mapper; this.events = events; }
    public List<SmsWorkflow> list(String tenantId) { return workflows.findByTenantIdOrderByUpdatedAtDesc(tenantId); }
    public List<SmsWorkflowExecution> executions(String tenantId, String workflowId) { require(tenantId, workflowId); return executions.findByTenantIdAndWorkflowIdOrderByCreatedAtDesc(tenantId, workflowId); }
    @Transactional public SmsWorkflow create(String tenantId, CreateWorkflowRequest request) {
        SmsWorkflow workflow = workflows.save(new SmsWorkflow(tenantId, request.name(), request.workflowType() == null ? SmsWorkflowType.MARKETING : request.workflowType(), request.template(), request.consentRequired()));
        events.publish(DomainEvent.forTenant("SmsWorkflowCreated", workflow.getWorkflowId(), tenantId, Map.of("type", workflow.getWorkflowType().name()))); return workflow;
    }
    @Transactional public SmsWorkflow activate(String tenantId, String workflowId) { SmsWorkflow workflow = require(tenantId, workflowId); workflow.activate(); return workflows.save(workflow); }
    @Transactional public SmsWorkflow pause(String tenantId, String workflowId) { SmsWorkflow workflow = require(tenantId, workflowId); workflow.pause(); return workflows.save(workflow); }
    @Transactional public SmsWorkflowExecution trigger(String tenantId, String workflowId, TriggerRequest request) {
        SmsWorkflow workflow = require(tenantId, workflowId);
        if (workflow.getStatus() != SmsWorkflowStatus.ACTIVE) throw new IllegalStateException("SMS workflow is not active");
        Contact contact = contacts.findByTenantIdAndPhoneNumber(tenantId, request.toPhoneNumber()).orElse(null);
        if (contact != null && (contact.getConsentStatus() == ContactConsentStatus.WITHDRAWN || contact.getDncStatus() == DncStatus.BLOCKED)) throw new IllegalStateException("Recipient is withdrawn or on the DNC registry");
        if (workflow.isConsentRequired() && (contact == null || contact.getConsentStatus() != ContactConsentStatus.CONSENTED)) throw new IllegalStateException("Marketing SMS requires recorded consent");
        String variablesJson = json(request.variables()); String body = render(workflow.getTemplate(), request.variables());
        SmsWorkflowExecution execution = executions.save(new SmsWorkflowExecution(workflowId, tenantId, request.toPhoneNumber(), variablesJson));
        SmsDelivery delivery = deliveries.send(tenantId, new SmsMessage(tenantId, request.toPhoneNumber(), body), workflow.getWorkflowType().name(), workflowId);
        execution.result(delivery); execution = executions.save(execution);
        events.publish(DomainEvent.forTenant("SmsWorkflowTriggered", execution.getExecutionId(), tenantId, Map.of("workflowId", workflowId, "status", execution.getStatus().name()))); return execution;
    }
    private SmsWorkflow require(String tenantId, String workflowId) { return workflows.findByTenantIdAndWorkflowId(tenantId, workflowId).orElseThrow(() -> new EntityNotFoundException("Unknown SMS workflow: " + workflowId)); }
    private String render(String template, Map<String, String> variables) { Matcher matcher = VARIABLE.matcher(template); StringBuffer result = new StringBuffer(); while (matcher.find()) matcher.appendReplacement(result, Matcher.quoteReplacement(variables == null ? "" : variables.getOrDefault(matcher.group(1), ""))); matcher.appendTail(result); return result.toString(); }
    private String json(Map<String, String> variables) { try { return mapper.writeValueAsString(variables == null ? Map.of() : variables); } catch (JsonProcessingException exception) { throw new IllegalArgumentException("Workflow variables must be JSON serializable", exception); } }
    public record CreateWorkflowRequest(String name, SmsWorkflowType workflowType, String template, boolean consentRequired) { }
    public record TriggerRequest(String toPhoneNumber, Map<String, String> variables) { }
}
