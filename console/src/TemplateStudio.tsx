import { useEffect, useMemo, useRef, useState } from 'react';
import { Background, Controls, ReactFlow, ReactFlowProvider } from '@xyflow/react';
import { ArrowLeft, ArrowRight, Check, Layers3, Play, RefreshCw, Search, X } from 'lucide-react';
import { AGENT_TEMPLATES, TEMPLATE_GUARDRAILS, filterTemplates, templateSafetyScenario } from './agentTemplates';
import { applyVibeFlow, createSimulationTestCase, createTemplateSetup, generateVibeFlow, listAgentTools, listTemplateSetups, listVibeFlowGenerations, saveTemplateSetup, updateDraftVersion, type AgentToolDto, type AgentVersionDto, type TemplateSetupConfig, type TemplateSetupDto, type VibeFlowGenerationDto } from './api';
import { layoutGraph } from './graphMapping';
import { PhaseNode } from './PhaseNode';
import './template-studio.css';

const nodeTypes = { phaseNode: PhaseNode };
const steps = ['Configure', 'Connections', 'Knowledge & voice', 'Review'];
export function TemplateStudio({ tenantId, onClose, onCreated }: { tenantId: string; onClose: () => void; onCreated: (setup: TemplateSetupDto, version: AgentVersionDto, scenarioSaved: boolean) => void }) {
  const dialog = useRef<HTMLDialogElement>(null);
  const [query, setQuery] = useState('');
  const [industry, setIndustry] = useState('');
  const [useCase, setUseCase] = useState('');
  const [selected, setSelected] = useState(AGENT_TEMPLATES[0]);
  const [setups, setSetups] = useState<TemplateSetupDto[]>([]);
  const [setup, setSetup] = useState<TemplateSetupDto | null>(null);
  const [tools, setTools] = useState<AgentToolDto[]>([]);
  const [toolQuery, setToolQuery] = useState('');
  const visibleTools = tools.filter(tool => `${tool.name} ${tool.description}`.toLowerCase().includes(toolQuery.trim().toLowerCase()));
  const [proposal, setProposal] = useState<VibeFlowGenerationDto | null>(null);
  const [view, setView] = useState<'workflow' | 'preview'>('workflow');
  const [theme, setTheme] = useState(document.documentElement.dataset.theme === 'light' ? 'light' : 'dark');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [dirty, setDirty] = useState(false);
  const requestId = useRef(crypto.randomUUID());
  const [name, setName] = useState(selected.name);
  const video = useRef<HTMLVideoElement>(null);
  const config = setup?.config;
  const filtered = filterTemplates(query, industry, useCase);
  const graph = useMemo(() => proposal ? layoutGraph(proposal.graph) : null, [proposal]);
  const [nodeId, setNodeId] = useState<string | null>(null);
  const selectedTool = proposal?.graph.nodes.find(n => n.id === nodeId)?.toolName;

  useEffect(() => {
    dialog.current?.showModal();
    const observer = new MutationObserver(() => setTheme(document.documentElement.dataset.theme === 'light' ? 'light' : 'dark'));
    observer.observe(document.documentElement, {attributes:true, attributeFilter:['data-theme']});
    let cancelled = false;
    listTemplateSetups(tenantId).then(data => { if (!cancelled) setSetups(data); }).catch(e => { if (!cancelled) setError(String(e.message || e)); });
    return () => { cancelled = true; observer.disconnect(); };
  }, [tenantId]);
  useEffect(() => {
    if (!setup) return;
    let cancelled = false;
    listAgentTools(tenantId, setup.agentId).then(data => { if (!cancelled) setTools(data); }).catch(e => { if (!cancelled) setError(String(e.message || e)); });
    return () => { cancelled = true; };
  }, [tenantId, setup?.agentId]);
  function update(patch: Partial<TemplateSetupConfig>) {
    setSetup(s => s ? {...s, config:{...s.config, ...patch, generationId:null}} : s);
    setProposal(null); setDirty(true); setNotice('Unsaved setup changes');
  }
  async function action(fn: () => Promise<void>) {
    if (busy) return;
    setBusy(true); setError('');
    try { await fn(); } catch(e) { setError(e instanceof Error ? e.message : String(e)); } finally { setBusy(false); }
  }
  async function persist(next = setup) {
    if (!next) throw new Error('No setup selected.');
    const saved = await saveTemplateSetup(tenantId, next);
    setSetup(saved); setDirty(false); setNotice('Setup saved');
    return saved;
  }
  function close() {
    if (busy || (dirty && !window.confirm('Leave without saving the latest setup changes?'))) return;
    video.current?.pause(); onClose();
  }
  async function start() {
    const defaults: TemplateSetupConfig = { name:name.trim(), goal:selected.goal, instructions:TEMPLATE_GUARDRAILS, welcome:'Hello, how can I help you today?', voiceId:'', language:'en-IN', model:'', step:0, tools:[], generationId:null };
    const created = await createTemplateSetup(tenantId, requestId.current, selected.id, defaults);
    setSetup(created); setNotice('New agent setup saved. No version has been published.'); setView('workflow');
  }
  async function resume(saved: TemplateSetupDto) {
    const template = AGENT_TEMPLATES.find(t => t.id === saved.templateId);
    if (!template) throw new Error('Template version is unavailable.');
    setSelected(template); setSetup(saved); setDirty(false); setView('workflow');
    const history = await listVibeFlowGenerations(tenantId, saved.agentId);
    setProposal(history.find(p => p.generationId === saved.config.generationId) || null);
  }
  async function generate() {
    const saved = await persist();
    const result = await generateVibeFlow(tenantId, saved.agentId, { objective:saved.config.goal, context:`Holos template ${saved.templateId}, version 1.\n${saved.config.instructions}\nUse only supported selected capabilities. Disclose unsupported steps rather than inventing them.`, toolBindings:saved.config.tools });
    setProposal(result); setView('workflow');
    await persist({...saved, config:{...saved.config, generationId:result.generationId}});
  }
  async function install() {
    if (!setup || !proposal || dirty) return;
    const applied = await applyVibeFlow(tenantId, setup.agentId, proposal.generationId);
    const configured = await updateDraftVersion(tenantId, setup.agentId, applied.version.versionId, applied.version.promptText, applied.version.graph,
      {voiceId:config?.voiceId, languageCode:config?.language, llmModel:config?.model},
      {welcomeMessage:config?.welcome},
      {...applied.version.dynamicVariables, holos_template_id:selected.id, holos_template_version:'1'}, applied.version.toolBindings);
    // A saved scenario is what makes "test before you publish" concrete for a new template draft. It
    // never blocks the draft: if it cannot be saved the author is told and can add one in Simulation.
    let scenarioSaved = true;
    try { await createSimulationTestCase(tenantId, templateSafetyScenario(selected, setup.agentId)); } catch { scenarioSaved = false; }
    onCreated(setup, configured, scenarioSaved);
  }
  return <dialog id="holos-template-studio" ref={dialog} className="template-studio" aria-labelledby="template-studio-title" onCancel={e => {e.preventDefault(); close();}}>
    <header className="template-studio-header"><div><h2 id="template-studio-title">{setup ? selected.name : 'Agent templates'}</h2><span>{setup ? 'New agent setup · Template v1' : 'Holos library · 10 industries'}</span></div><button type="button" onClick={close} disabled={busy} aria-label="Close template library"><X size={20}/></button></header>
    {error && <div className="template-feedback" role="alert">{error}</div>}
    {!setup ? <div className="template-catalog">
      <aside className="template-catalog-list">
        <label><Search size={15}/> Search<input value={query} onChange={e=>setQuery(e.target.value)} placeholder="Search templates"/></label>
        <label>Industry<select value={industry} onChange={e=>setIndustry(e.target.value)}><option value="">All industries</option>{AGENT_TEMPLATES.map(t=><option key={t.id} value={t.id}>{t.industry}</option>)}</select></label>
        <label>Use case<select value={useCase} onChange={e=>setUseCase(e.target.value)}><option value="">All use cases</option>{[...new Set(AGENT_TEMPLATES.map(t=>t.useCase))].map(v=><option key={v}>{v}</option>)}</select></label>
        <div className="template-results" aria-label="Templates">{filtered.map(t=><button className={selected.id===t.id?'is-selected':''} key={t.id} onClick={()=>{setSelected(t);setName(t.name);requestId.current=crypto.randomUUID();setNodeId(null);}}><strong>{t.name}</strong><small>{t.industry} · {t.useCase}</small></button>)}{!filtered.length && <p>No matching templates.</p>}</div>
        {setups.length>0 && <details><summary>Resume saved setup ({setups.length})</summary>{setups.map(s=><button key={s.id} disabled={busy} onClick={()=>void action(()=>resume(s))}>{s.config.name}</button>)}</details>}
      </aside>
      <section className="template-detail">
        <div className="template-detail-toolbar"><div role="group" aria-label="Template view"><button aria-pressed={view==='workflow'} onClick={()=>setView('workflow')}><Layers3 size={16}/> Workflow</button><button aria-pressed={view==='preview'} onClick={()=>setView('preview')}><Play size={16}/> Recorded preview</button></div></div>
        <h3>{selected.name}</h3><p>{selected.goal}</p>
        {view==='preview' ? <video key={`${selected.id}-${theme}`} ref={video} controls playsInline preload="metadata" src={`/assets/voice-replays/${selected.id}-${theme}.mp4`} aria-label={`${selected.industry} recorded demo`}/> : <><p className="template-caption">Template outline · Executable graph is generated from your registered capabilities.</p><ol className="template-outline">{selected.steps.map((step,i)=><li key={step}><span>{i+1}</span><strong>{step}</strong></li>)}</ol></>}
        <details><summary>Requirements and safety</summary><ul>{selected.requirements.map(r=><li key={r}>{r}</li>)}</ul><p>{TEMPLATE_GUARDRAILS}</p></details>
        <label>Agent name<input value={name} maxLength={200} onChange={e=>setName(e.target.value)}/></label>
        <button className="template-primary" disabled={busy||!name.trim()} onClick={()=>void action(start)}>Use template <ArrowRight size={16}/></button>
      </section>
    </div> : <div className="template-wizard">
      <nav className="template-steps" aria-label="Setup steps">{steps.map((label,i)=><span key={label} aria-current={config?.step===i?'step':undefined}><b>{i+1}</b>{label}</span>)}</nav>
      <div className="template-wizard-body">
      {config?.step===1 && <label>Search capabilities<input type="search" value={toolQuery} onChange={e=>setToolQuery(e.target.value)} placeholder="Tool name or purpose"/><span>{visibleTools.length} of {tools.length} tools</span></label>}
      {config?.step===0 && <><h3>Configure your agent</h3><label>Agent name<input value={config.name} readOnly/></label><label>Main goal<textarea value={config.goal} maxLength={4000} rows={4} onChange={e=>update({goal:e.target.value})}/></label><label>Welcome message<input value={config.welcome} maxLength={1000} onChange={e=>update({welcome:e.target.value})}/></label><details><summary>Advanced generation instructions and guardrails</summary><textarea value={config.instructions} maxLength={8000} rows={8} onChange={e=>update({instructions:e.target.value})}/></details></>}
      {config?.step===1 && <><h3>Connect capabilities</h3><p>Choose authorized tools for this agent. Registration does not prove provider connectivity.</p><a href="/integrations.html" target="_blank" rel="noopener noreferrer">Manage connections and credentials</a><button onClick={()=>void action(async()=>setTools(await listAgentTools(tenantId, setup.agentId)))} disabled={busy}><RefreshCw size={15}/> Refresh tools</button><div className="template-tools">{visibleTools.map(t=><details key={t.name}><summary><label><input type="checkbox" checked={config.tools.includes(t.name)} disabled={!t.enabled} onChange={e=>update({tools:e.target.checked?[...config.tools,t.name]:config.tools.filter(n=>n!==t.name)})}/>{t.name}</label><span>{t.enabled?'Registered':'Disabled'}</span></summary><p>{t.description}</p><dl><dt>Authentication</dt><dd>{t.authLevel}</dd><dt>Confirmation</dt><dd>{t.confirmationRequired?'Required':'Not required'}</dd><dt>Timeout / attempts</dt><dd>{t.timeoutMs} ms / {t.maxAttempts}</dd><dt>Source</dt><dd>{t.source}</dd></dl></details>)}</div>{!tools.length && <p>No registered tools returned. Connect the required capabilities before generating a flow.</p>}</>}
      {config?.step===2 && <><h3>Knowledge and voice</h3><a href="/knowledge.html" target="_blank" rel="noopener noreferrer">Manage knowledge sources</a><p>Knowledge binding and advanced runtime policies remain available in the existing builder and integration settings.</p><div className="template-form-grid"><label>Language<select value={config.language} onChange={e=>update({language:e.target.value})}>{['en-IN','hi-IN','en-US','en-GB','es','fr','de','ar'].map(l=><option key={l}>{l}</option>)}</select></label><label>Voice ID<input value={config.voiceId} maxLength={120} placeholder="Workspace default" onChange={e=>update({voiceId:e.target.value})}/></label><label>Model ID<input value={config.model} maxLength={80} placeholder="Workspace default" onChange={e=>update({model:e.target.value})}/></label></div></>}
      {config?.step===3 && <><div className="template-detail-toolbar"><h3>Review generated workflow</h3><button disabled={busy||!config.goal.trim()||!config.tools.length} onClick={()=>void action(generate)}><RefreshCw size={16}/>{proposal?'Regenerate':'Generate workflow'}</button></div><p>{config.name} · {config.language} · {config.tools.length} selected tools</p>{proposal && graph ? <><p>{proposal.summary}</p><div className="template-graph"><ReactFlowProvider><ReactFlow nodes={graph.nodes} edges={graph.edges} nodeTypes={nodeTypes} nodesDraggable={false} nodesConnectable={false} edgesReconnectable={false} fitView minZoom={.1} onNodeClick={(_,n)=>setNodeId(n.id)}><Background/><Controls showInteractive={false}/></ReactFlow></ReactFlowProvider></div>{nodeId && <aside className="template-node-details"><strong>{nodeId}</strong><p>{selectedTool ? tools.find(t=>t.name===selectedTool)?.description : proposal.graph.nodes.find(n=>n.id===nodeId)?.workflowKey}</p><button onClick={()=>setNodeId(null)}>Close details</button></aside>}<details><summary>Accessible workflow list</summary><ol>{proposal.graph.nodes.map(n=><li key={n.id}>{n.id}: {n.toolName||n.workflowKey} ({n.phase})</li>)}</ol><ul>{proposal.graph.edges.map((e,i)=><li key={i}>{e.from} → {e.to}: {e.when||'on completion'}</li>)}</ul></details><ul>{proposal.safetyNotes.map(n=><li key={n}>{n}</li>)}</ul><p>Not tested · Unpublished. Test the saved draft in the existing runtime preview before publishing.</p></> : <p>No generated graph yet. Only the server-validated proposal can become an agent draft.</p>}</>}
      </div>
      <footer className="template-wizard-footer"><span role="status">{busy?'Working...':notice}</span><div><button disabled={busy} onClick={()=>void action(async()=>{await persist();})}>Save setup</button>{config && config.step>0 && <button disabled={busy} onClick={()=>void action(async()=>{await persist({...setup,config:{...config,step:config.step-1}});})}><ArrowLeft size={16}/> Back</button>}{config && config.step<3 ? <button className="template-primary" disabled={busy||!config.goal.trim()} onClick={()=>void action(async()=>{await persist({...setup,config:{...config,step:config.step+1}});})}>Continue <ArrowRight size={16}/></button> : <button className="template-primary" disabled={busy||!proposal||dirty||proposal.status==='REJECTED'} onClick={()=>void action(install)}><Check size={16}/> Create unpublished draft</button>}</div></footer>
    </div>}
  </dialog>;
}
