import { useEffect, useRef, useState } from "react";
import { motion } from "framer-motion";
import {
  ApiError,
  endFlowTestSession,
  sendFlowTestTurn,
  startFlowTestSession,
  type FlowTurnTraceDto,
} from "./api";

interface TranscriptLine {
  speaker: "customer" | "agent" | "system";
  text: string;
  status?: string;
}

// Same technique voice-demo.js already uses for its own "voice" feature: the browser's own speech
// APIs, not a server-processed audio pipeline. Stated in the panel copy, not just here — Retell's
// equivalent tab genuinely streams audio to a server-side STT; this doesn't, and claiming otherwise
// in the UI would be the kind of overclaim this codebase has consistently avoided.
const SpeechRecognitionCtor: typeof window.SpeechRecognition | undefined =
  typeof window !== "undefined" ? window.SpeechRecognition ?? window.webkitSpeechRecognition : undefined;

export function TestPanel({
  tenantId,
  agentId,
  versionId,
  agentType,
  onClose,
  onTurnTrace,
  onSessionReset,
  stale = false,
}: {
  tenantId: string;
  agentId: string;
  versionId: string;
  agentType: "SINGLE_PROMPT" | "CONVERSATION_FLOW";
  onClose: () => void;
  /** Called with what the server recorded for each turn, so the workbench can show a real trace. */
  onTurnTrace?: (turn: FlowTurnTraceDto) => void;
  /** Called whenever a fresh test session begins, so a trace never mixes two runs. */
  onSessionReset?: () => void;
  stale?: boolean;
}) {
  const [authorized, setAuthorized] = useState(false);
  const [invalidated, setInvalidated] = useState(stale);
  useEffect(() => { if (stale) setInvalidated(true); }, [stale]);
  const [testSessionId, setTestSessionId] = useState<string | null>(null);
  const [transcript, setTranscript] = useState<TranscriptLine[]>([]);
  const [input, setInput] = useState("");
  const [busy, setBusy] = useState(false);
  const [flowComplete, setFlowComplete] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [listening, setListening] = useState(false);
  const transcriptEndRef = useRef<HTMLDivElement>(null);
  const testSessionIdRef = useRef<string | null>(null);

  useEffect(() => {
    testSessionIdRef.current = testSessionId;
  }, [testSessionId]);

  useEffect(() => {
    if (agentType !== "CONVERSATION_FLOW" || !authorized) {
      return;
    }
    let cancelled = false;
    setError(null);
    setTranscript([]);
    setFlowComplete(false);
    onSessionReset?.();
    startFlowTestSession(tenantId, agentId, versionId)
      .then((result) => {
        if (!cancelled) setTestSessionId(result.testSessionId);
        else void endFlowTestSession(tenantId, result.testSessionId).catch(() => {});
      })
      .catch((err) => {
        if (!cancelled) setError(err instanceof ApiError ? err.message : String(err));
      });
    return () => {
      cancelled = true;
      // Ending is a 204 no-op even if the session never finished starting, or already ended —
      // nothing here needs to await or handle a failure.
      if (testSessionIdRef.current) {
        void endFlowTestSession(tenantId, testSessionIdRef.current).catch(() => {});
      }
    };
    // Deliberately re-runs only when the thing under test changes, not on every render.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [tenantId, agentId, versionId, agentType, authorized]);

  useEffect(() => {
    transcriptEndRef.current?.scrollIntoView({ behavior: "smooth", block: "end" });
  }, [transcript]);

  async function sendTurn(text: string) {
    if (!testSessionId || !text.trim() || busy || flowComplete || stale || invalidated) {
      return;
    }
    setBusy(true);
    setTranscript((current) => [...current, { speaker: "customer", text }]);
    try {
      const result = await sendFlowTestTurn(tenantId, testSessionId, text);
      if (result.trace) onTurnTrace?.(result.trace);
      setTranscript((current) => [
        ...current,
        { speaker: "agent", text: result.message, status: result.status },
      ]);
      if (result.flowComplete) {
        setFlowComplete(true);
      }
      speak(result.message);
    } catch (err) {
      setTranscript((current) => [
        ...current,
        { speaker: "system", text: err instanceof ApiError ? err.message : String(err) },
      ]);
    } finally {
      setBusy(false);
    }
  }

  function handleSend() {
    const text = input.trim();
    if (!text) return;
    setInput("");
    void sendTurn(text);
  }

  function handleMic() {
    if (!SpeechRecognitionCtor) return;
    const recognition = new SpeechRecognitionCtor();
    recognition.lang = "en-US";
    recognition.interimResults = false;
    recognition.maxAlternatives = 1;
    recognition.onstart = () => setListening(true);
    recognition.onend = () => setListening(false);
    recognition.onerror = () => setListening(false);
    recognition.onresult = (event: SpeechRecognitionEvent) => {
      const text = event.results[0]?.[0]?.transcript;
      if (text) void sendTurn(text);
    };
    recognition.start();
  }

  function speak(text: string) {
    if (!("speechSynthesis" in window)) return;
    window.speechSynthesis.cancel();
    window.speechSynthesis.speak(new SpeechSynthesisUtterance(text));
  }

  async function handleRestart() {
    if (testSessionId) {
      await endFlowTestSession(tenantId, testSessionId).catch(() => {});
    }
    setTestSessionId(null);
    setTranscript([]);
    setFlowComplete(false);
    setError(null);
    onSessionReset?.();
    try {
      const result = await startFlowTestSession(tenantId, agentId, versionId);
      setTestSessionId(result.testSessionId);
    } catch (err) {
      setError(err instanceof ApiError ? err.message : String(err));
    }
  }

  return (
    <motion.aside
      className="test-panel"
      initial={{ opacity: 0, x: 24 }}
      animate={{ opacity: 1, x: 0 }}
      exit={{ opacity: 0, x: 24 }}
      transition={{ duration: 0.16, ease: "easeOut" }}
    >
      <div className="test-panel-header">
        <span className="test-panel-title">Preview saved version</span>
        <button type="button" className="test-panel-close" onClick={onClose} aria-label="Close test panel">
          &times;
        </button>
      </div>

      <p className="test-panel-hint">Version: {versionId}</p>
      {(stale || invalidated) && <p className="test-panel-hint test-panel-error" role="alert">Configuration changed. Close this preview, save your changes, and start a fresh test.</p>}
      {agentType !== "CONVERSATION_FLOW" ? (
        <p className="test-panel-hint">
          Testing isn't available yet for a Single Prompt agent — only Conversation Flow. Save this
          agent as a flow to test it here.
        </p>
      ) : !authorized ? (
        <div className="test-panel-hint"><p>This runtime test uses configured workflows and tools, not mocked results. Tools may change connected systems. Use a test workspace and fictional data. Test identity is pre-verified; this does not validate the production verification flow.</p><button type="button" disabled={stale || invalidated} onClick={() => setAuthorized(true)}>Authorize and start runtime test</button></div>
      ) : error ? (
        <p className="test-panel-hint test-panel-error">{error}</p>
      ) : !testSessionId ? (
        <p className="test-panel-hint">Starting a test session…</p>
      ) : (
        <>
          <p className="test-panel-hint">
            Runs this saved version's graph directly — no phone number, no carrier, and nothing here
            reaches Call History. Voice input uses your browser's own speech recognition, the same
            way <code>/voice/demo</code> does; it is not the tenant's configured speech provider.
          </p>

          <div className="test-panel-transcript">
            {transcript.length === 0 && <p className="test-panel-empty">Say something to begin.</p>}
            {transcript.map((line, index) => (
              <div key={index} className={`test-panel-line test-panel-line--${line.speaker}`}>
                <span className="test-panel-line-speaker">
                  {line.speaker === "customer" ? "You" : line.speaker === "agent" ? "Agent" : "System"}
                </span>
                <span className="test-panel-line-text">{line.text}</span>
                {line.status && line.status !== "COMPLETED" && (
                  <span className="test-panel-line-status">{line.status}</span>
                )}
              </div>
            ))}
            <div ref={transcriptEndRef} />
          </div>

          {flowComplete ? (
            <div className="test-panel-complete">
              <span>Flow complete.</span>
              <button type="button" onClick={handleRestart}>Test again</button>
            </div>
          ) : (
            <div className="test-panel-composer">
              <input
                value={input}
                onChange={(e) => setInput(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === "Enter") handleSend();
                }}
                placeholder="Type what the caller would say…"
                disabled={busy || stale || invalidated}
              />
              <button type="button" onClick={handleSend} disabled={busy || stale || invalidated || !input.trim()}>
                Send
              </button>
              {SpeechRecognitionCtor && (
                <button
                  type="button"
                  className={listening ? "test-panel-mic is-listening" : "test-panel-mic"}
                  onClick={handleMic}
                  disabled={busy || stale || invalidated || listening}
                  aria-label="Speak instead of typing"
                  title="Speak instead of typing"
                >
                  ●
                </button>
              )}
            </div>
          )}
        </>
      )}
    </motion.aside>
  );
}
