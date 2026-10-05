import type { EdgeCondition } from "./api";

/** Branch conditions an edge can carry. Shared by the workbench route editor and its tests. */
export const EDGE_CONDITIONS: Array<{ value: EdgeCondition | ""; label: string; hint: string }> = [
  { value: "", label: "Always", hint: "Taken when this step completes — what a plain edge has always meant." },
  { value: "COMPLETED", label: "On success", hint: "Taken when this step completes." },
  { value: "REJECTED", label: "On rejection", hint: "Taken when this step refuses the input, instead of asking again." },
  { value: "HANDED_OFF", label: "After handoff", hint: "Taken after the call goes to a person — use for audit or wrap-up steps." },
];
