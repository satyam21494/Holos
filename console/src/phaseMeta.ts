import {
  CheckCircle2,
  CircleHelp,
  ClipboardList,
  Inbox,
  type LucideIcon,
  PhoneForwarded,
  Search,
  ShieldCheck,
  UserCheck,
  Zap,
} from "lucide-react";
import type { WorkflowPhase } from "./api";

// One entry per WorkflowPhase, in the exact order FlowGraphValidator enforces edges must only
// ever move forward through — the same order GraphEditorApp.PHASES already lists, kept here
// alongside the color/label/icon a developer actually reads off the canvas rather than
// duplicated. Real Lucide glyphs (the same icon set the rest of this site already loads via the
// CDN script for its plain-HTML pages) instead of a bare letter badge — a phase is a recognizable
// shape at a glance, not something you have to read to place.
export interface PhaseMeta {
  phase: WorkflowPhase;
  color: string;
  label: string;
  hint: string;
  icon: LucideIcon;
}

export const PHASE_META: Record<WorkflowPhase, PhaseMeta> = {
  INTAKE: { phase: "INTAKE", color: "#45d8ff", label: "Intake", hint: "Collect what's missing from the caller", icon: Inbox },
  IDENTITY: { phase: "IDENTITY", color: "#b98cff", label: "Identity", hint: "Verify the caller before anything sensitive", icon: UserCheck },
  VALIDATION: { phase: "VALIDATION", color: "#ffba49", label: "Validation", hint: "Reject bad input before it reaches a provider", icon: ShieldCheck },
  LOOKUP: { phase: "LOOKUP", color: "#35d0c9", label: "Lookup", hint: "Read-only — finishes the turn if data is found", icon: Search },
  CONFIRMATION: { phase: "CONFIRMATION", color: "#d8f34a", label: "Confirmation", hint: "Explicit yes before acting", icon: CircleHelp },
  ACTION: { phase: "ACTION", color: "#ff9a52", label: "Action", hint: "The real side effect this workflow exists for", icon: Zap },
  RESULT: { phase: "RESULT", color: "#35c98a", label: "Result", hint: "Speak back what happened", icon: CheckCircle2 },
  AUDIT: { phase: "AUDIT", color: "#7d8a99", label: "Audit", hint: "Record what happened for later review", icon: ClipboardList },
  HANDOFF: { phase: "HANDOFF", color: "#ff625c", label: "Handoff", hint: "Hand the call to a person", icon: PhoneForwarded },
};

export const PHASE_ORDER: WorkflowPhase[] = [
  "INTAKE",
  "IDENTITY",
  "VALIDATION",
  "LOOKUP",
  "CONFIRMATION",
  "ACTION",
  "RESULT",
  "AUDIT",
  "HANDOFF",
];
