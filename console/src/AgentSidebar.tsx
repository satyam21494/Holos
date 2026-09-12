import { motion } from "framer-motion";
import { PanelLeftClose } from "lucide-react";
import type {
  AgentDefinitionDto,
  AgentToolDto,
  AgentVersionDto,
  AgentVersionStatus,
  DataRetentionPolicy,
  ModelCatalogEntryDto,
  PiiHandling,
  WhoSpeaksFirst,
} from "./api";
import type { AutosaveStatus } from "./costEstimate";
import { estimateCallCost } from "./costEstimate";

const PROMOTABLE_STATUSES: AgentVersionStatus[] = ["STAGING", "PRODUCTION", "ARCHIVED"];

const WHO_SPEAKS_FIRST_OPTIONS: WhoSpeaksFirst[] = ["AGENT", "CALLER"];
const RETENTION_OPTIONS: DataRetentionPolicy[] = ["KEEP_FOREVER", "DAYS_30", "DAYS_90", "DAYS_365"];
const PII_OPTIONS: PiiHandling[] = ["EVERYTHING", "EVERYTHING_EXCEPT_PII", "BASIC_ATTRIBUTES_ONLY"];
const INTERRUPTION_LABELS = ["Relaxed", "Balanced", "Aggressive"];

export interface DynamicVariableRow {
  key: string;
  value: string;
}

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

  agentType: "SINGLE_PROMPT" | "CONVERSATION_FLOW";
  onAgentTypeChange: (value: "SINGLE_PROMPT" | "CONVERSATION_FLOW") => void;
  promptText: string;
  onPromptTextChange: (value: string) => void;

  voiceId: string;
  onVoiceIdChange: (value: string) => void;
  languageCode: string;
  onLanguageCodeChange: (value: string) => void;
  llmModel: string;
  onLlmModelChange: (value: string) => void;
  /** Null while GET /api/v1/models hasn't resolved yet (or failed) -- the Model field falls back
   * to a plain text input in that case rather than an empty, useless dropdown. */
  modelCatalog: ModelCatalogEntryDto[] | null;

  promoteTarget: AgentVersionStatus;
  onPromoteTargetChange: (value: AgentVersionStatus) => void;
  promotedBy: string;
  onPromotedByChange: (value: string) => void;
  onPromote: () => void;
  onPublish: () => void;

  welcomeMessage: string;
  onWelcomeMessageChange: (value: string) => void;
  whoSpeaksFirst: WhoSpeaksFirst | "";
  onWhoSpeaksFirstChange: (value: WhoSpeaksFirst | "") => void;
  pauseBeforeSpeakingMs: string;
  onPauseBeforeSpeakingMsChange: (value: string) => void;
  interruptionSensitivity: string;
  onInterruptionSensitivityChange: (value: string) => void;
  reminderIntervalSeconds: string;
  onReminderIntervalSecondsChange: (value: string) => void;
  reminderCount: string;
  onReminderCountChange: (value: string) => void;
  voicemailDetectionEnabled: boolean;
  onVoicemailDetectionEnabledChange: (value: boolean) => void;
  ivrHangupEnabled: boolean;
  onIvrHangupEnabledChange: (value: boolean) => void;
  dataRetentionPolicy: DataRetentionPolicy | "";
  onDataRetentionPolicyChange: (value: DataRetentionPolicy | "") => void;
  piiHandling: PiiHandling | "";
  onPiiHandlingChange: (value: PiiHandling | "") => void;

  dynamicVariables: DynamicVariableRow[];
  onDynamicVariablesChange: (rows: DynamicVariableRow[]) => void;

  availableTools: AgentToolDto[];
  toolBindings: string[];
  onToolBindingsChange: (names: string[]) => void;

  autosaveStatus: AutosaveStatus;
}

/** Everything that used to be four stacked rows above the canvas, now grouped into collapsible
 * sections in a side panel — the canvas is the point of this page, not the form above it. */
export function AgentSidebar(props: AgentSidebarProps) {
  if (props.collapsed) {
    return null;
  }

  return (
    <motion.aside
      id="agent-configuration-panel"
      className="agent-sidebar"
      aria-labelledby="agent-configuration-heading"
      initial={{ opacity: 0, x: -16 }}
      animate={{ opacity: 1, x: 0 }}
      transition={{ duration: 0.16, ease: "easeOut" }}
    >
      <header className="agent-sidebar-header">
        <div className="agent-sidebar-heading">
          <span id="agent-configuration-heading">Agent configuration</span>
          <small>Draft, test, and publish</small>
        </div>
        <button
          id="agent-configuration-toggle"
          type="button"
          className="sidebar-panel-toggle"
          onClick={props.onToggleCollapsed}
          title="Close agent configuration"
          aria-label="Close agent configuration"
          aria-controls="agent-configuration-panel"
          aria-expanded="true"
        >
          <PanelLeftClose size={16} aria-hidden="true" />
        </button>
      </header>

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

        <details className="sidebar-details" open={Boolean(props.newAgentName)}>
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
          Authoring mode
          <select value={props.agentType} onChange={(e) => props.onAgentTypeChange(e.target.value as "SINGLE_PROMPT" | "CONVERSATION_FLOW")} disabled={Boolean(props.versionId)}>
            <option value="CONVERSATION_FLOW">Conversation flow</option>
            <option value="SINGLE_PROMPT">Single prompt</option>
          </select>
          <span className="sidebar-hint">{props.versionId ? "Loaded versions keep their runtime contract." : "Choose the runtime contract for the next draft."}</span>
        </label>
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
          <button type="button" onClick={props.onLoadVersion} disabled={!props.versionId}>Load version</button>
        </div>

        <details className="sidebar-details" open>
          <summary>Prompt</summary>
          <label className="sidebar-field">
            System instructions
            <textarea
              value={props.promptText}
              onChange={(e) => props.onPromptTextChange(e.target.value)}
              placeholder="You are a careful customer-care agent…"
              rows={7}
              maxLength={12000}
              disabled={props.agentType !== "SINGLE_PROMPT"}
            />
          </label>
          <p className="sidebar-hint">
            {props.agentType === "SINGLE_PROMPT"
              ? <>Use dynamic variables as <code>{"{{customer_name}}"}</code>. Prompt text is saved with the version.</>
              : "Switch to Single prompt before creating a draft to author system instructions."}
          </p>
        </details>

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
            <ModelSelect
              value={props.llmModel}
              onChange={props.onLlmModelChange}
              catalog={props.modelCatalog}
            />
          </label>
          <p className="sidebar-hint">
            Only LIVE models can actually drive a call today — see the{" "}
            <a href="/models" target="_blank" rel="noopener noreferrer">full model catalog</a> for
            why the rest are listed as planned.
          </p>
          <CostEstimateRow llmModel={props.llmModel} catalog={props.modelCatalog} />
        </details>

        <div className="sidebar-field-row">
          <button type="button" className="sidebar-primary" onClick={props.onSaveAsNewVersion} disabled={!props.agentId}>
            Save {props.agentType === "SINGLE_PROMPT" ? "prompt" : "canvas"} as new draft
          </button>
        </div>
        <AutosaveIndicator status={props.autosaveStatus} />
      </section>

      <section className="sidebar-section">
        <h3>Behavior &amp; compliance</h3>
        <p className="sidebar-hint">
          Changes here autosave to this draft a moment after you stop typing — no separate save
          step. Only meaningful while the loaded version is still DRAFT.
        </p>

        <label className="sidebar-field">
          Welcome message
          <textarea
            value={props.welcomeMessage}
            onChange={(e) => props.onWelcomeMessageChange(e.target.value)}
            placeholder="Thanks for calling — how can I help?"
            rows={2}
            maxLength={2000}
          />
        </label>

        <label className="sidebar-field">
          Who speaks first
          <select
            value={props.whoSpeaksFirst}
            onChange={(e) => props.onWhoSpeaksFirstChange(e.target.value as WhoSpeaksFirst | "")}
          >
            <option value="">workspace default</option>
            {WHO_SPEAKS_FIRST_OPTIONS.map((option) => (
              <option key={option} value={option}>{option === "AGENT" ? "Agent" : "Caller"}</option>
            ))}
          </select>
        </label>

        <div className="sidebar-field-row">
          <label className="sidebar-field">
            Pause before speaking (ms)
            <input
              type="number"
              min={0}
              max={10000}
              value={props.pauseBeforeSpeakingMs}
              onChange={(e) => props.onPauseBeforeSpeakingMsChange(e.target.value)}
              placeholder="0"
            />
          </label>
          <label className="sidebar-field">
            Interruption sensitivity
            <select
              value={props.interruptionSensitivity}
              onChange={(e) => props.onInterruptionSensitivityChange(e.target.value)}
            >
              <option value="">workspace default</option>
              {INTERRUPTION_LABELS.map((label, index) => (
                <option key={label} value={index}>{label}</option>
              ))}
            </select>
          </label>
        </div>

        <details className="sidebar-details">
          <summary>Voicemail &amp; IVR</summary>
          <div className="sidebar-field-row">
            <label className="sidebar-field">
              Reminder interval (s)
              <input
                type="number"
                min={1}
                max={300}
                value={props.reminderIntervalSeconds}
                onChange={(e) => props.onReminderIntervalSecondsChange(e.target.value)}
                placeholder="10"
              />
            </label>
            <label className="sidebar-field">
              Reminder count
              <input
                type="number"
                min={0}
                max={10}
                value={props.reminderCount}
                onChange={(e) => props.onReminderCountChange(e.target.value)}
                placeholder="0"
              />
            </label>
          </div>
          <label className="sidebar-field sidebar-field-checkbox">
            <input
              type="checkbox"
              checked={props.voicemailDetectionEnabled}
              onChange={(e) => props.onVoicemailDetectionEnabledChange(e.target.checked)}
            />
            Detect voicemail and leave a message instead of talking to a machine
          </label>
          <label className="sidebar-field sidebar-field-checkbox">
            <input
              type="checkbox"
              checked={props.ivrHangupEnabled}
              onChange={(e) => props.onIvrHangupEnabledChange(e.target.checked)}
            />
            Hang up automatically on IVR/hold-music detection
          </label>
        </details>

        <details className="sidebar-details" open>
          <summary>Compliance (BFSI)</summary>
          <label className="sidebar-field">
            Data retention
            <select
              value={props.dataRetentionPolicy}
              onChange={(e) => props.onDataRetentionPolicyChange(e.target.value as DataRetentionPolicy | "")}
            >
              <option value="">workspace default</option>
              {RETENTION_OPTIONS.map((option) => (
                <option key={option} value={option}>{option.replace("_", " ")}</option>
              ))}
            </select>
          </label>
          <label className="sidebar-field">
            PII in transcripts
            <select
              value={props.piiHandling}
              onChange={(e) => props.onPiiHandlingChange(e.target.value as PiiHandling | "")}
            >
              <option value="">workspace default</option>
              {PII_OPTIONS.map((option) => (
                <option key={option} value={option}>{option.replace(/_/g, " ")}</option>
              ))}
            </select>
          </label>
          <p className="sidebar-hint">
            Configuration only for now — transcripts are always redacted the same way regardless of
            this setting until enforcement wiring ships.
          </p>
        </details>
      </section>

      <section className="sidebar-section">
        <h3>Dynamic variables</h3>
        <p className="sidebar-hint">
          Reference these in the prompt as <code>{"{{variable_name}}"}</code>. Substituted at call
          time; an unknown placeholder is left as literal text.
        </p>
        <DynamicVariableEditor rows={props.dynamicVariables} onChange={props.onDynamicVariablesChange} />
      </section>

      <section className="sidebar-section">
        <h3>Tools</h3>
        <p className="sidebar-hint">Only tools enabled for this tenant and industry can be attached to a draft.</p>
        {props.availableTools.length === 0 ? (
          <p className="sidebar-hint">Select an agent to load its available tools.</p>
        ) : (
          <div className="tool-catalog">
            {props.availableTools.map((tool) => {
              const checked = props.toolBindings.includes(tool.name);
              return (
                <label className="tool-catalog-row" key={tool.name}>
                  <input
                    className="tool-catalog-checkbox"
                    type="checkbox"
                    checked={checked}
                    onChange={(e) => props.onToolBindingsChange(
                      e.target.checked
                        ? [...props.toolBindings, tool.name]
                        : props.toolBindings.filter((name) => name !== tool.name),
                    )}
                  />
                  <span>
                    <strong>{tool.name}</strong>
                    <small>{tool.description}</small>
                    <small className="tool-catalog-meta">{tool.source.toLowerCase()} · {tool.authLevel.toLowerCase()}</small>
                  </span>
                </label>
              );
            })}
          </div>
        )}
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
        <button type="button" className="sidebar-primary" onClick={props.onPublish} disabled={!props.versionId || props.selectedVersionStatus !== "DRAFT"}>
          Publish to production
        </button>
      </section>
    </motion.aside>
  );
}

const AUTOSAVE_LABEL: Record<AutosaveStatus, string> = {
  idle: "",
  pending: "Unsaved changes…",
  saving: "Saving…",
  saved: "Saved",
  error: "Autosave failed",
};

function AutosaveIndicator({ status }: { status: AutosaveStatus }) {
  if (status === "idle") return null;
  return <span className={`sidebar-autosave sidebar-autosave-${status}`}>{AUTOSAVE_LABEL[status]}</span>;
}

/** Model picker backed by the real GET /api/v1/models catalog — falls back to a plain text input
 * (the old behavior) if the catalog hasn't loaded, so this never blocks editing on a slow/failed
 * fetch. LIVE entries are selectable; PLANNED ones are shown but disabled, since selecting one
 * today would silently do nothing at runtime (see ModelIntegrationStatus's own javadoc). */
function ModelSelect({
  value,
  onChange,
  catalog,
}: {
  value: string;
  onChange: (value: string) => void;
  catalog: ModelCatalogEntryDto[] | null;
}) {
  if (!catalog || catalog.length === 0) {
    return (
      <input value={value} onChange={(e) => onChange(e.target.value)} placeholder="workspace default" />
    );
  }
  const live = catalog.filter((model) => model.integrationStatus === "LIVE");
  const planned = catalog.filter((model) => model.integrationStatus === "PLANNED");
  // A value not present in the catalog (hand-typed before this dropdown existed, or a value from
  // an older catalog build) stays selectable and visible rather than silently discarded.
  const isKnown = catalog.some((model) => model.modelId === value);
  return (
    <select value={value} onChange={(e) => onChange(e.target.value)}>
      <option value="">Workspace default</option>
      {!isKnown && value.trim() && <option value={value}>{value} (custom)</option>}
      {live.length > 0 && (
        <optgroup label="Live">
          {live.map((model) => (
            <option key={model.modelId} value={model.modelId}>
              {model.displayName}
            </option>
          ))}
        </optgroup>
      )}
      {planned.length > 0 && (
        <optgroup label="Planned — not yet wired to a call">
          {planned.map((model) => (
            <option key={model.modelId} value={model.modelId} disabled>
              {model.displayName}
            </option>
          ))}
        </optgroup>
      )}
    </select>
  );
}

function CostEstimateRow({ llmModel, catalog }: { llmModel: string; catalog: ModelCatalogEntryDto[] | null }) {
  const estimate = estimateCallCost(llmModel, catalog);
  if (!estimate) {
    return null;
  }
  const range =
    estimate.lowUsd === estimate.highUsd
      ? `$${estimate.lowUsd.toFixed(3)}`
      : `$${estimate.lowUsd.toFixed(3)}–$${estimate.highUsd.toFixed(3)}`;
  return (
    <p className="sidebar-hint sidebar-cost-estimate">
      {estimate.displayName}: ~{range}/min (AI model only, sourced —{" "}
      <a href="/models" target="_blank" rel="noopener noreferrer">telephony shown separately</a>)
      {estimate.integrationStatus === "PLANNED" && (
        <span className="sidebar-cost-estimate-caveat"> — planned, not live</span>
      )}
    </p>
  );
}

function DynamicVariableEditor({
  rows,
  onChange,
}: {
  rows: DynamicVariableRow[];
  onChange: (rows: DynamicVariableRow[]) => void;
}) {
  const updateRow = (index: number, patch: Partial<DynamicVariableRow>) => {
    onChange(rows.map((row, i) => (i === index ? { ...row, ...patch } : row)));
  };
  const removeRow = (index: number) => {
    onChange(rows.filter((_, i) => i !== index));
  };
  const addRow = () => {
    onChange([...rows, { key: "", value: "" }]);
  };

  return (
    <div className="dynamic-variable-editor">
      {rows.map((row, index) => (
        <div className="sidebar-field-row dynamic-variable-row" key={index}>
          <input
            value={row.key}
            onChange={(e) => updateRow(index, { key: e.target.value })}
            placeholder="business_name"
          />
          <input
            value={row.value}
            onChange={(e) => updateRow(index, { value: e.target.value })}
            placeholder="Acme Bank"
          />
          <button type="button" onClick={() => removeRow(index)} aria-label="Remove variable">×</button>
        </div>
      ))}
      <button type="button" className="graph-editor-toolbar-ghost" onClick={addRow}>+ Add variable</button>
    </div>
  );
}
