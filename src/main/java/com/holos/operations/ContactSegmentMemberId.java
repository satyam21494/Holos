package com.holos.operations;

import jakarta.persistence.Embeddable;
import java.io.Serializable;

@Embeddable
public class ContactSegmentMemberId implements Serializable {
    private Long segmentId; private Long contactId;
    protected ContactSegmentMemberId() {}
    public ContactSegmentMemberId(Long segmentId, Long contactId) { this.segmentId = segmentId; this.contactId = contactId; }
    public Long getSegmentId() { return segmentId; } public Long getContactId() { return contactId; }
    @Override public boolean equals(Object other) { if (!(other instanceof ContactSegmentMemberId id)) return false; return java.util.Objects.equals(segmentId, id.segmentId) && java.util.Objects.equals(contactId, id.contactId); }
    @Override public int hashCode() { return java.util.Objects.hash(segmentId, contactId); }
}
