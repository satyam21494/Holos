import { useEffect, useState } from "react";
import { listPhoneNumbers, type TenantPhoneNumberDto } from "./api";

type Binding =
  | { kind: "idle" }
  | { kind: "unavailable" }
  | { kind: "none" }
  | { kind: "bound"; number: TenantPhoneNumberDto };

/**
 * Where a call enters this flow — shown above the canvas rather than as a draggable node, because
 * it is not part of the graph and must never be saved into one.
 *
 * <p>This is the honest form of "let me pick Twilio or Exotel in my flow." The carrier is a
 * property of the phone number, resolved before any node runs, so a conversation node could not
 * choose it without misrepresenting how a call actually arrives. Showing the real binding here
 * gives an author the same answer — which carrier, which number, which agent — in the place they
 * are already looking, and links to where it is actually changed.
 */
export function TriggerBar({ tenantId, agentId }: { tenantId: string; agentId: string }) {
  const [binding, setBinding] = useState<Binding>({ kind: "idle" });

  useEffect(() => {
    if (!tenantId || !agentId) {
      setBinding({ kind: "idle" });
      return;
    }
    let cancelled = false;
    listPhoneNumbers(tenantId)
      .then((numbers) => {
        if (cancelled) return;
        const bound = numbers.find((n) => n.agentId === agentId);
        setBinding(bound ? { kind: "bound", number: bound } : { kind: "none" });
      })
      // Provisioning is feature-flagged off in most environments; that is "unknown", not a failure
      // worth showing an error for.
      .catch(() => {
        if (!cancelled) setBinding({ kind: "unavailable" });
      });
    return () => {
      cancelled = true;
    };
  }, [tenantId, agentId]);

  if (binding.kind === "idle") {
    return null;
  }

  return (
    <div className={`trigger-bar${binding.kind === "bound" ? " is-live" : ""}`}>
      <span className="trigger-label">Call arrives</span>
      {binding.kind === "bound" && (
        <>
          <span className="trigger-number mono">{binding.number.phoneNumber}</span>
          <span className="trigger-via">via</span>
          <span className="trigger-provider">{binding.number.provider}</span>
        </>
      )}
      {binding.kind === "none" && (
        <span className="trigger-muted">No number routes to this agent yet</span>
      )}
      {binding.kind === "unavailable" && (
        <span className="trigger-muted">Number routing isn’t enabled in this environment</span>
      )}
      <span className="trigger-arrow" aria-hidden="true">
        →
      </span>
      <span className="trigger-muted">this flow</span>
      <a className="trigger-link" href={`/console?tenant=${encodeURIComponent(tenantId)}`}>
        Manage numbers
      </a>
    </div>
  );
}
