package com.holos.operations;

import jakarta.persistence.EntityNotFoundException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContactService {
    private final ContactRepository contacts; private final ContactSegmentRepository segments; private final ContactSegmentMemberRepository members;
    public ContactService(ContactRepository contacts, ContactSegmentRepository segments, ContactSegmentMemberRepository members) { this.contacts = contacts; this.segments = segments; this.members = members; }
    public List<Contact> list(String tenantId, ContactConsentStatus consent) { return consent == null ? contacts.findByTenantIdOrderByUpdatedAtDesc(tenantId) : contacts.findByTenantIdAndConsentStatus(tenantId, consent); }
    @Transactional
    public ImportResult importContacts(String tenantId, List<ContactInput> inputs) {
        Set<String> seen = new HashSet<>(); int inserted = 0; int deduped = 0;
        for (ContactInput input : inputs == null ? List.<ContactInput>of() : inputs) {
            if (input.phoneNumber() == null || input.phoneNumber().isBlank() || !seen.add(input.phoneNumber())) { deduped++; continue; }
            if (contacts.findByTenantIdAndPhoneNumber(tenantId, input.phoneNumber()).isPresent()) { deduped++; continue; }
            contacts.save(new Contact(tenantId, input.externalReference(), input.fullName(), input.phoneNumber(), input.email(), input.tagsJson() == null ? "[]" : input.tagsJson(), input.attributesJson() == null ? "{}" : input.attributesJson())); inserted++;
        }
        return new ImportResult(inserted, deduped);
    }
    public Contact consent(String tenantId, String contactId, ContactConsentStatus status, String source) { Contact contact = require(tenantId, contactId); contact.updateConsent(status, source); return contacts.save(contact); }
    public Contact dnc(String tenantId, String contactId, DncStatus status) { Contact contact = require(tenantId, contactId); contact.updateDnc(status); return contacts.save(contact); }
    public List<ContactSegment> segments(String tenantId) { return segments.findByTenantIdOrderByNameAsc(tenantId); }
    public ContactSegment createSegment(String tenantId, String name, String criteriaJson) { return segments.save(new ContactSegment(tenantId, name, criteriaJson == null ? "{}" : criteriaJson)); }
    @Transactional
    public void addToSegment(String tenantId, String segmentId, List<String> contactIds) { ContactSegment segment = segments.findByTenantIdAndSegmentId(tenantId, segmentId).orElseThrow(() -> new EntityNotFoundException("Unknown segment: " + segmentId)); for (String contactId : contactIds == null ? List.<String>of() : contactIds) { Contact contact = require(tenantId, contactId); if (!members.existsBySegmentIdAndContactId(segment.getId(), contact.getId())) members.save(new ContactSegmentMember(segment, contact)); } }
    public Contact require(String tenantId, String contactId) { return contacts.findByTenantIdAndContactId(tenantId, contactId).orElseThrow(() -> new EntityNotFoundException("Unknown contact: " + contactId)); }
    public record ContactInput(String externalReference, String fullName, String phoneNumber, String email, String tagsJson, String attributesJson) {}
    public record ImportResult(int inserted, int deduplicated) {}
}
