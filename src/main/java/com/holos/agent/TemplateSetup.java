package com.holos.agent;

import jakarta.persistence.*;

@Entity
@Table(name = "agent_template_setup")
public class TemplateSetup {
    @Id String id;
    @Column(name = "tenant_id", nullable = false, length = 80) String tenantId;
    @Column(name = "agent_id", nullable = false, length = 80) String agentId;
    @Column(name = "template_id", nullable = false, length = 80) String templateId;
    @Column(name = "config_json", nullable = false, columnDefinition = "TEXT") String configJson;
    @Version Long revision;
    protected TemplateSetup() {}
    TemplateSetup(String id, String tenantId, String agentId, String templateId, String configJson) {
        this.id = id; this.tenantId = tenantId; this.agentId = agentId;
        this.templateId = templateId; this.configJson = configJson;
    }
}
