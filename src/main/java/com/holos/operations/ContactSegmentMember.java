package com.holos.operations;

import jakarta.persistence.*;

@Entity
@Table(name = "contact_segment_member")
public class ContactSegmentMember {
    @EmbeddedId private ContactSegmentMemberId id;
    @ManyToOne(fetch = FetchType.LAZY) @MapsId("segmentId") @JoinColumn(name = "segment_id") private ContactSegment segment;
    @ManyToOne(fetch = FetchType.LAZY) @MapsId("contactId") @JoinColumn(name = "contact_id") private Contact contact;
    protected ContactSegmentMember() {}
    public ContactSegmentMember(ContactSegment segment, Contact contact) { this.segment = segment; this.contact = contact; this.id = new ContactSegmentMemberId(segment.getId(), contact.getId()); }
}
