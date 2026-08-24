import { useEffect, useMemo, useState } from "react";
import { motion } from "framer-motion";
import {
  ApiError,
  createSimulationPersona,
  createSimulationTestCase,
  getSimulationRegression,
  listSimulationPersonas,
  listSimulationResults,
  listSimulationTestCases,
  runSimulationBatch,
  type SimulationPersonaDto,
  type SimulationResultDto,
  type SimulationTestCaseDto,
} from "./api";

const STATUS_OPTIONS = ["", "NEEDS_INPUT", "NEEDS_VERIFICATION", "NEEDS_CONFIRMATION", "COMPLETED", "HANDED_OFF", "REJECTED"];

export function SimulationPanel({
  tenantId,
  agentId,
  versionId,
  versions,
  onClose,
}: {
  tenantId: string;
  agentId: string;
  versionId: string;
  versions: Array<{ versionId: string; versionNumber: number; status: string }>;
  onClose: () => void;
}) {
  const [personas, setPersonas] = useState<SimulationPersonaDto[]>([]);
  const [testCases, setTestCases] = useState<SimulationTestCaseDto[]>([]);
  const [selectedCaseIds, setSelectedCaseIds] = useState<string[]>([]);
  const [baselineVersionId, setBaselineVersionId] = useState("");
  const [results, setResults] = useState<SimulationResultDto[]>([]);
  const [selectedResult, setSelectedResult] = useState<SimulationResultDto | null>(null);
  const [runSummary, setRunSummary] = useState<{ runId: string; passed: number; failed: number; regressions: number } | null>(null);
  const [personaName, setPersonaName] = useState("");
  const [caseName, setCaseName] = useState("");
  const [caseInput, setCaseInput] = useState("");
  const [caseExpectedStatus, setCaseExpectedStatus] = useState("");
  const [caseMustContain, setCaseMustContain] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const otherVersions = useMemo(
    () => versions.filter((version) => version.versionId !== versionId),
    [versions, versionId],
  );

  async function refresh() {
    setError(null);
    try {
      const [loadedPersonas, loadedCases] = await Promise.all([
        listSimulationPersonas(tenantId),
        listSimulationTestCases(tenantId, agentId),
      ]);
      setPersonas(loadedPersonas);
      setTestCases(loadedCases);
      setSelectedCaseIds((current) => current.filter((id) => loadedCases.some((testCase) => testCase.testCaseId === id)));
    } catch (err) {
      setError(err instanceof ApiError ? err.message : String(err));
    }
  }

  useEffect(() => {
    void refresh();
    // The panel is intentionally reset only when the authored agent changes.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tenantId, agentId]);

  async function addPersona() {
    if (!personaName.trim() || busy) return;
    setBusy(true);
    try {
      await createSimulationPersona(tenantId, { name: personaName.trim(), objective: "Validate a realistic customer journey" });
      setPersonaName("");
      await refresh();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : String(err));
    } finally {
      setBusy(false);
    }
  }

  async function addCase() {
    if (!caseName.trim() || !caseInput.trim() || busy) return;
    setBusy(true);
    try {
      await createSimulationTestCase(tenantId, {
        agentId,
        name: caseName.trim(),
        personaId: personas[0]?.personaId ?? null,
        turns: [{
          input: caseInput.trim(),
          expectedStatus: caseExpectedStatus || null,
          mustContain: caseMustContain.split(",").map((item) => item.trim()).filter(Boolean),
          mustNotContain: [],
        }],
      });
      setCaseName("");
      setCaseInput("");
      setCaseExpectedStatus("");
      setCaseMustContain("");
      await refresh();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : String(err));
    } finally {
      setBusy(false);
    }
  }

  async function runBatch() {
    if (!selectedCaseIds.length || busy) return;
    setBusy(true);
    setError(null);
    setSelectedResult(null);
    try {
      const run = await runSimulationBatch(tenantId, {
        agentId,
        candidateVersionId: versionId,
        baselineVersionId: baselineVersionId || null,
        testCaseIds: selectedCaseIds,
      });
      const [results, regression] = await Promise.all([
        listSimulationResults(tenantId, run.runId),
        baselineVersionId ? getSimulationRegression(tenantId, run.runId) : Promise.resolve({ regressions: 0 }),
      ]);
      setRunSummary({ runId: run.runId, passed: run.passedCases, failed: run.failedCases, regressions: regression.regressions });
      setResults(results);
      setSelectedResult(results[0] ?? null);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : String(err));
    } finally {
      setBusy(false);
    }
  }

  function toggleCase(testCaseId: string) {
    setSelectedCaseIds((current) => current.includes(testCaseId)
      ? current.filter((id) => id !== testCaseId)
      : [...current, testCaseId]);
  }

  return (
    <motion.aside
      className="simulation-panel"
      initial={{ opacity: 0, x: 24 }}
      animate={{ opacity: 1, x: 0 }}
      exit={{ opacity: 0, x: 24 }}
      transition={{ duration: 0.16, ease: "easeOut" }}
    >
      <div className="simulation-panel-header">
        <div>
          <span className="simulation-kicker">SIMULATION / BATCH TESTING</span>
          <h2>Find regressions before publishing.</h2>
        </div>
        <button type="button" className="test-panel-close" onClick={onClose} aria-label="Close simulation panel">&times;</button>
      </div>
      <p className="simulation-panel-hint">
        Persist realistic personas and scripted calls, replay each transcript, and compare a draft against a baseline version.
      </p>

      {error && <p className="test-panel-hint test-panel-error">{error}</p>}

      <section className="simulation-section">
        <div className="simulation-section-title">Personas <span>{personas.length}</span></div>
        <div className="simulation-inline-form">
          <input value={personaName} onChange={(event) => setPersonaName(event.target.value)} placeholder="e.g. cautious cardholder" />
          <button type="button" onClick={() => void addPersona()} disabled={busy || !personaName.trim()}>Add</button>
        </div>
        <div className="simulation-chip-row">
          {personas.slice(0, 5).map((persona) => <span className="simulation-chip" key={persona.personaId}>{persona.name}</span>)}
          {!personas.length && <span className="simulation-muted">Add a persona to make scripts legible.</span>}
        </div>
      </section>

      <section className="simulation-section">
        <div className="simulation-section-title">Test cases <span>{testCases.length}</span></div>
        <div className="simulation-case-list">
          {testCases.map((testCase) => (
            <label className={`simulation-case ${selectedCaseIds.includes(testCase.testCaseId) ? "is-selected" : ""}`} key={testCase.testCaseId}>
              <input type="checkbox" checked={selectedCaseIds.includes(testCase.testCaseId)} onChange={() => toggleCase(testCase.testCaseId)} />
              <span>
                <strong>{testCase.name}</strong>
                <small>{testCase.turns.length} turn{testCase.turns.length === 1 ? "" : "s"} · {testCase.personaId ? "persona attached" : "no persona"}</small>
              </span>
            </label>
          ))}
          {!testCases.length && <span className="simulation-muted">No cases yet. Create the first one below.</span>}
        </div>
        <div className="simulation-create-case">
          <input value={caseName} onChange={(event) => setCaseName(event.target.value)} placeholder="Case name" />
          <input value={caseInput} onChange={(event) => setCaseInput(event.target.value)} placeholder="Caller says…" />
          <div className="simulation-two-col">
            <select value={caseExpectedStatus} onChange={(event) => setCaseExpectedStatus(event.target.value)} aria-label="Expected status">
              {STATUS_OPTIONS.map((status) => <option key={status} value={status}>{status || "Any status"}</option>)}
            </select>
            <input value={caseMustContain} onChange={(event) => setCaseMustContain(event.target.value)} placeholder="Must contain (comma separated)" />
          </div>
          <button type="button" onClick={() => void addCase()} disabled={busy || !caseName.trim() || !caseInput.trim()}>Save test case</button>
        </div>
      </section>

      <section className="simulation-section simulation-run-section">
        <div className="simulation-section-title">Run batch</div>
        <label className="simulation-field-label">Baseline version <span>optional</span></label>
        <select value={baselineVersionId} onChange={(event) => setBaselineVersionId(event.target.value)}>
          <option value="">No baseline comparison</option>
          {otherVersions.map((version) => <option value={version.versionId} key={version.versionId}>v{version.versionNumber} · {version.status}</option>)}
        </select>
        <button type="button" className="simulation-run-button" onClick={() => void runBatch()} disabled={busy || !selectedCaseIds.length}>
          {busy ? "Running…" : `Run ${selectedCaseIds.length || "selected"} case${selectedCaseIds.length === 1 ? "" : "s"}`}
        </button>
        {runSummary && (
          <div className="simulation-summary">
            <div><strong>{runSummary.passed}</strong><span>passed</span></div>
            <div className={runSummary.failed ? "has-failure" : ""}><strong>{runSummary.failed}</strong><span>failed</span></div>
            {baselineVersionId && <div className={runSummary.regressions ? "has-regression" : ""}><strong>{runSummary.regressions}</strong><span>regressions</span></div>}
          </div>
        )}
        {results.length > 0 && (
          <div className="simulation-result-list" aria-label="Batch results">
            {results.map((result, index) => (
              <button
                type="button"
                className={`simulation-result-row ${selectedResult?.resultId === result.resultId ? "is-selected" : ""}`}
                key={result.resultId}
                onClick={() => setSelectedResult(result)}
              >
                <span>{index + 1}. {result.testCaseId.replace(/^case_/, "case ")}</span>
                <strong className={result.passed ? "is-pass" : "is-fail"}>{result.passed ? "PASS" : result.regression ? "REGRESSION" : "FAIL"}</strong>
              </button>
            ))}
          </div>
        )}
      </section>

      {selectedResult && (
        <section className="simulation-section simulation-replay">
          <div className="simulation-section-title">Transcript replay <span>{selectedResult.passed ? "PASS" : "FAIL"}</span></div>
          {selectedResult.transcript.map((line, index) => (
            <div className={`simulation-replay-line simulation-replay-line--${line.speaker}`} key={`${line.turn}-${index}`}>
              <small>{line.speaker} {line.status ? `· ${line.status}` : ""}</small>
              <span>{line.text}</span>
            </div>
          ))}
          {selectedResult.failureReason && <p className="simulation-failure">{selectedResult.failureReason}</p>}
        </section>
      )}
    </motion.aside>
  );
}
