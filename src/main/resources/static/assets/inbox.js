(() => {
  const state = { tenant: null, channel: "", search: "", sessions: [], selected: null };
  const $ = (id) => document.getElementById(id);
  const api = async (path, options = {}) => {
    const response = await fetch(path, { credentials: "same-origin", headers: { Accept: "application/json", "Content-Type": "application/json" }, ...options });
    if (!response.ok) throw new Error(await response.text() || `Request failed (${response.status})`);
    return response.status === 204 ? null : response.json();
  };
  const storedTenant = () => { try { return localStorage.getItem("holos-tenant"); } catch (error) { return null; } };
  const tenantId = () => state.tenant || $("tenant-id").value.trim() || "demo-tenant";
  const esc = (value) => String(value ?? "").replace(/[&<>"']/g, (character) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[character]);
  const date = (value) => value ? new Date(value).toLocaleString([], { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" }) : "—";

  async function resolveWorkspace() {
    const session = await (window.holosSession || Promise.resolve({}));
    state.tenant = session.tenantId || new URLSearchParams(location.search).get("tenant") || storedTenant() || "demo-tenant";
    $("tenant-id").value = state.tenant;
    await load();
  }

  async function load() {
    setState("Loading");
    try {
      const suffix = new URLSearchParams({ limit: "100" });
      if (state.channel) suffix.set("channel", state.channel);
      if (state.search) suffix.set("search", state.search);
      state.sessions = await api(`/api/v1/tenants/${encodeURIComponent(tenantId())}/conversations/sessions?${suffix}`);
      renderList();
      setState("Live");
      if (state.selected) {
        const fresh = state.sessions.find((row) => row.id === state.selected.id);
        if (fresh) await select(fresh, false);
      }
    } catch (error) {
      state.sessions = [];
      renderList();
      setState("Unavailable");
    }
  }

  function setState(value) { $("list-state").innerHTML = `<i></i> ${value}`; }
  function renderList() {
    $("session-count").textContent = `${state.sessions.length} session${state.sessions.length === 1 ? "" : "s"}`;
    const list = $("session-list");
    list.textContent = "";
    if (!state.sessions.length) { list.innerHTML = '<div class="inbox-empty"><i data-lucide="inbox"></i><p>No conversations match this view.</p></div>'; icons(); return; }
    state.sessions.forEach((row) => {
      const button = document.createElement("button"); button.type = "button"; button.className = "session-card" + (state.selected?.id === row.id ? " is-selected" : "");
      button.innerHTML = `<span class="channel-badge">${esc(row.channel)}</span><strong>${esc(row.customerId || row.phoneNumber || row.externalSessionId)}</strong><span>${esc(row.intent || row.summary || "No intent yet")}</span><small>${esc(row.status)} · ${date(row.lastActivityAt)}</small>`;
      button.addEventListener("click", () => select(row, true)); list.append(button);
    }); icons();
  }
  async function select(row, fetchDetail) {
    state.selected = row; renderList();
    let detail = { session: row, messages: [] };
    if (/^\d+$/.test(row.id) && fetchDetail) { try { detail = await api(`/api/v1/tenants/${encodeURIComponent(tenantId())}/conversations/sessions/${row.id}`); } catch (e) {} }
    renderConversation(detail); renderInspector(detail.session);
  }
  function renderConversation(detail) {
    const row = detail.session; const panel = $("conversation-panel"); panel.textContent = "";
    const head = document.createElement("header"); head.className = "conversation-head"; head.innerHTML = `<div><span class="channel-badge">${esc(row.channel)}</span><h2>${esc(row.customerId || row.phoneNumber || row.externalSessionId)}</h2><span class="conversation-sub">${esc(row.externalSessionId)} · ${esc(row.status)}</span></div><button class="product-button" id="complete-session" type="button">Complete</button>`; panel.append(head);
    const transcript = document.createElement("div"); transcript.className = "transcript-list";
    if (!detail.messages?.length) transcript.innerHTML = '<div class="inbox-empty"><i data-lucide="message-circle"></i><p>No stored messages yet. Send the first reply below.</p></div>';
    else detail.messages.forEach((message) => { const bubble = document.createElement("article"); bubble.className = `message-bubble ${message.direction.toLowerCase()}`; bubble.innerHTML = `<div class="message-meta"><span>${esc(message.senderType)}</span><span>${date(message.occurredAt)}</span><span>${esc(message.deliveryStatus)}</span></div><div>${esc(message.content)}</div>`; transcript.append(bubble); });
    panel.append(transcript);
    if (/^\d+$/.test(row.id)) { const composer = document.createElement("form"); composer.className = "composer"; composer.id = "composer"; composer.innerHTML = '<textarea id="reply" maxlength="4000" placeholder="Reply with a redacted message..."></textarea><button class="product-button product-button--signal" type="submit" aria-label="Send reply"><i data-lucide="send"></i></button>'; panel.append(composer); composer.addEventListener("submit", sendMessage); }
    $("complete-session")?.addEventListener("click", completeSession); icons();
  }
  function renderInspector(row) { $("session-inspector").innerHTML = `<div class="inspector-group"><span class="inspector-label">Channel</span><div class="inspector-value"><span class="status-dot"></span>${esc(row.channel)}</div></div><div class="inspector-group"><span class="inspector-label">Status</span><div class="inspector-value">${esc(row.status)}</div></div><div class="inspector-group"><span class="inspector-label">Intent</span><div class="inspector-value mono">${esc(row.intent || "Not classified")}</div></div><div class="inspector-group"><span class="inspector-label">Campaign</span><div class="inspector-value mono">${esc(row.campaignId || "None")}</div></div><div class="inspector-group"><span class="inspector-label">Last activity</span><div class="inspector-value">${date(row.lastActivityAt)}</div></div>`; }
  async function sendMessage(event) { event.preventDefault(); const text = $("reply").value.trim(); if (!text || !state.selected) return; await api(`/api/v1/tenants/${encodeURIComponent(tenantId())}/conversations/sessions/${state.selected.id}/messages`, { method: "POST", body: JSON.stringify({ direction: "OUTBOUND", senderType: "operator", content: text }) }); $("reply").value = ""; await select(state.selected, true); }
  async function completeSession() { if (!state.selected) return; await api(`/api/v1/tenants/${encodeURIComponent(tenantId())}/conversations/sessions/${state.selected.id}/complete`, { method: "POST" }); await load(); }
  function icons() { window.lucide?.createIcons(); }
  $("load").addEventListener("click", () => { state.tenant = $("tenant-id").value.trim(); load(); });
  let searchTimer; $("search").addEventListener("input", (event) => { clearTimeout(searchTimer); searchTimer = setTimeout(() => { state.search = event.target.value; load(); }, 240); });
  document.querySelectorAll("[data-channel]").forEach((button) => button.addEventListener("click", () => { document.querySelectorAll("[data-channel]").forEach((item) => item.classList.remove("is-active")); button.classList.add("is-active"); state.channel = button.dataset.channel; load(); }));
  $("new-session").addEventListener("click", () => $("new-session-dialog").showModal());
  $("new-session-form").addEventListener("submit", async (event) => { if (event.submitter?.value === "cancel") return; event.preventDefault(); try { const created = await api(`/api/v1/tenants/${encodeURIComponent(tenantId())}/conversations/sessions`, { method: "POST", body: JSON.stringify({ channel: $("new-channel").value, customerId: $("new-customer").value, phoneNumber: $("new-phone").value, intent: $("new-intent").value }) }); $("new-session-dialog").close(); await load(); await select(created, false); } catch (error) { $("dialog-note").textContent = error.message; } });
  document.addEventListener("DOMContentLoaded", () => { icons(); resolveWorkspace(); });
})();
