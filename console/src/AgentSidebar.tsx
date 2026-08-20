import { motion } from "framer-motion";
import type { AgentDefinitionDto, AgentVersionDto, AgentVersionStatus } from "./api";

const PROMOTABLE_STATUSES: AgentVersionStatus[] = ["STAGING", "PRODUCTION", "ARCHIVED"];

export interface AgentSidebarProps {
  collapsed: boolean;
  onToggleCollapsed: () => void;

  tenantId: string;
  onTenantIdChange: (value: string) => void;
  onListAgents: () => void;

  agents: AgentDefinitionDto[];
  agentId: string;
  onSelectAgent: (agentId: string) => void;
  selectedAgentIndustry: string | undefined;

  newAgentName: string;
  onNewAgentNameChange: (value: string) => void;
  newAgentIndustry: string;
  onNewAgentIndustryChange: (value: string) => void;
  onCreateAgent: () => void;

  versions: AgentVersionDto[];
  versionId: string;
  onVersionIdChange: (value: string) => void;
  onLoadVersion: () => void;
  onSaveAsNewVersion: () => void;
  selectedVersionStatus: AgentVersionStatus | undefined;

  voiceId: string;
  onVoiceIdChange: (value: string) => void;
  languageCode: string;
  onLanguageCodeChange: (value: string) => void;
  llmModel: string;
  onLlmModelChange: (value: string) => void;

  promoteTarget: AgentVersionStatus;
  onPromoteTargetChange: (value: AgentVersionStatus) => void;
  promotedBy: string;
  onPromotedByChange: (value: string) => void;
  onPromote: () => void;
}

/** Everything that used to be four stacked rows above the canvas, now grouped into collapsible
 * sections in a side panel — the canvas is the point of this page, not the form above it. */
export function AgentSidebar(props: AgentSidebarProps) {
  if (props.collapsed) {
    return (
      <button type="button" className="sidebar-expand" onClick={props.onToggleCollapsed} aria-label="Expand panel">
        »
      </button>
    );
  }

  return (
    <motion.aside
      className="agent-sidebar"
      initial={{ opacity: 0, x: -16 }}
      animate={{ opacity: 1, x: 0 }}
      transition={{ duration: 0.16, ease: "easeOut" }}
    >
      <button type="button" className="sidebar-collapse" onClick={props.onToggleCollapsed} aria-label="Collapse panel">
        «
      </button>

      <section className="sidebar-section">
        <h3>Tenant &amp; agent</h3>
        <label className="sidebar-field">
          Tenant id
          <div className="sidebar-field-row">
            <input
              value={props.tenantId}
              onChange={(e) => props.onTenantIdChange(e.target.value)}
              placeholder="acme-bank"
            />
            <button type="button" onClick={props.onListAgents}>List</button>
          </div>
        </label>

        <label className="sidebar-field">
          Agent
          <select value={props.agentId} onChange={(e) => props.onSelectAgent(e.target.value)}>
            <option value="">— select an agent —</option>
            {props.agents.map((agent) => (
              <option key={agent.agentId} value={agent.agentId}>
                {agent.name} ({agent.agentId})
              </option>
            ))}
          </select>
          {props.selectedAgentIndustry && <span className="sidebar-hint">{props.selectedAgentIndustry}</span>}
        </label>

        <details className="sidebar-details">
          <summary>New agent</summary>
          <label className="sidebar-field">
            Name
            <input value={props.newAgentName} onChange={(e) => props.onNewAgentNameChange(e.target.value)} placeholder="Utilities agent" />
          </label>
          <label className="sidebar-field">
            Industry
            <input value={props.newAgentIndustry} onChange={(e) => props.onNewAgentIndustryChange(e.target.value)} placeholder="utilities" />
          </label>
          <button type="button" onClick={props.onCreateAgent}>Create agent</button>
        </details>
      </section>

      <section className="sidebar-section">
        <h3>Version</h3>
        <label className="sidebar-field">
          Version
          <select value={props.versionId} onChange={(e) => props.onVersionIdChange(e.target.value)} disabled={!props.agentId}>
            <option value="">— select a version —</option>
            {props.versions.map((version) => (
              <option key={version.versionId} value={version.versionId}>
                v{version.versionNumber} · {version.status} · {version.agentType}
              </option>
            ))}
          </select>
          {props.selectedVersionStatus && <span className="sidebar-hint">currently {props.selectedVersionStatus}</span>}
        </label>
        <div className="sidebar-field-row">
          <button type="button" onClick={props.onLoadVersion} disabled={!props.versionId}>Load into canvas</button>
        </div>

        <details className="sidebar-details" open>
          <summary>Voice &amp; language</summary>
          <p className="sidebar-hint">
            Blank uses this workspace's default for each field. Set on save — changing any of these
            creates a new draft, the same as changing the graph.
          </p>
          <label className="sidebar-field">
            Voice
            <input
              value={props.voiceId}
              onChange={(e) => props.onVoiceIdChange(e.target.value)}
              placeholder="workspace default"
            />
          </label>
          <label className="sidebar-field">
            Language
            <input
              value={props.languageCode}
              onChange={(e) => props.onLanguageCodeChange(e.target.value)}
              placeholder="en-US"
            />
          </label>
          <label className="sidebar-field">
            Model
            <input
              value={props.llmModel}
              onChange={(e) => props.onLlmModelChange(e.target.value)}
              placeholder="workspace default"
            />
          </label>
        </details>

        <div className="sidebar-field-row">
          <button type="button" className="sidebar-primary" onClick={props.onSaveAsNewVersion} disabled={!props.agentId}>
            Save canvas as new draft
          </button>
        </div>
      </section>

      <section className="sidebar-section">
        <h3>Promote</h3>
        <label className="sidebar-field">
          Target status
          <select
            value={props.promoteTarget}
            onChange={(e) => props.onPromoteTargetChange(e.target.value as AgentVersionStatus)}
            disabled={!props.versionId}
          >
            {PROMOTABLE_STATUSES.map((s) => (
              <option key={s} value={s}>{s}</option>
            ))}
          </select>
        </label>
        <label className="sidebar-field">
          Promoted by
          <input
            value={props.promotedBy}
            onChange={(e) => props.onPromotedByChange(e.target.value)}
            placeholder="ops@holos"
            disabled={!props.versionId}
          />
        </label>
        <button type="button" onClick={props.onPromote} disabled={!props.versionId}>Promote</button>
      </section>
    </motion.aside>
  );
}
