(() => {
  const $ = (id) => document.getElementById(id);
  const api = async (path) => { const response = await fetch(path, { credentials: "same-origin", headers: { Accept: "application/json" } }); if (!response.ok) throw new Error(await response.text() || `Request failed (${response.status})`); return response.json(); };
  const text = (value) => String(value ?? "—").replace(/[&<>"']/g, (character) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[character]);
  const money = (value) => `$${Number(value).toFixed(value < 0.01 ? 4 : 3)}`;
  const costLabel = (cost) => cost.lowUsd === cost.highUsd ? `${money(cost.lowUsd)}<small>/min</small>` : `${money(cost.lowUsd)}–${money(cost.highUsd)}<small>/min</small>`;

  function modelCard(model) {
    const card = document.createElement("article");
    card.className = `model-card${model.integrationStatus === "LIVE" ? " is-live" : ""}`;
    card.innerHTML = `
      <div class="model-card-head">
        <div><h3>${text(model.displayName)}</h3><p class="model-card-provider">${text(model.provider)}</p></div>
        <span class="status-pill${model.integrationStatus === "PLANNED" ? " is-planned" : ""}">${text(model.integrationStatus)}</span>
      </div>
      <p class="model-card-category">${text(model.category).replaceAll("_", "-")}</p>
      <div class="model-card-cost">${costLabel(model.aiCostPerMinute)}</div>
      <p class="model-card-notes">${text(model.notes)}</p>
      <p class="model-card-source">${text(model.aiCostPerMinute.source)}</p>`;
    return card;
  }

  function telephonyCard(estimate) {
    const card = document.createElement("article");
    card.className = "telephony-card";
    card.innerHTML = `
      <h3>${text(estimate.market)}</h3>
      <div class="model-card-cost">${costLabel(estimate.costPerMinute)}</div>
      <p>${text(estimate.costPerMinute.source)}</p>`;
    return card;
  }

  async function load() {
    try {
      const catalog = await api("/api/v1/models");
      const live = catalog.models.filter((model) => model.integrationStatus === "LIVE");
      const planned = catalog.models.filter((model) => model.integrationStatus === "PLANNED");

      const liveGrid = $("live-grid");
      liveGrid.textContent = "";
      if (!live.length) { liveGrid.innerHTML = '<div class="inbox-empty"><p>No live models configured.</p></div>'; }
      live.forEach((model) => liveGrid.append(modelCard(model)));

      const plannedGrid = $("planned-grid");
      plannedGrid.textContent = "";
      planned.forEach((model) => plannedGrid.append(modelCard(model)));

      const telephonyGrid = $("telephony-grid");
      telephonyGrid.textContent = "";
      catalog.telephonyEstimates.forEach((estimate) => telephonyGrid.append(telephonyCard(estimate)));

      $("disclaimer").textContent = catalog.disclaimer;
      $("models-alert").hidden = true;
    } catch (error) {
      const alert = $("models-alert");
      alert.hidden = false;
      alert.textContent = "Model catalog is unavailable right now. Refresh to try again.";
    }
  }

  document.addEventListener("DOMContentLoaded", () => { window.lucide?.createIcons(); load(); });
})();
