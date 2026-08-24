/* Shared affordances for the sequential Holos setup surfaces.
 *
 * Preview modes are intentionally visual-only. They make empty/loading/error treatment
 * reviewable without mutating tenant state or pretending that a server response was received.
 */
(function () {
  "use strict";

  var messages = {
    empty: {
      title: "Nothing to show here yet",
      body: "This is the empty-state treatment for this surface. Loading a workspace or adding the first record restores the live view."
    },
    loading: {
      title: "Resolving workspace data",
      body: "The surface keeps its shape while Holos checks the tenant boundary and requests the latest configuration."
    },
    error: {
      title: "This surface could not be loaded",
      body: "The error-state treatment preserves the workspace boundary and gives the operator a clear route back to the live surface."
    }
  };

  function icon(name) {
    return '<i data-lucide="' + name + '" aria-hidden="true"></i>';
  }

  function ensureOverlay(flow) {
    var overlay = flow.querySelector(".setup-state-overlay");
    if (overlay) return overlay;
    overlay = document.createElement("div");
    overlay.className = "setup-state-overlay";
    overlay.setAttribute("role", "status");
    overlay.setAttribute("aria-live", "polite");
    overlay.hidden = true;
    flow.appendChild(overlay);
    return overlay;
  }

  function applyPreview(flow, state) {
    var overlay = ensureOverlay(flow);
    var copy = messages[state];
    flow.setAttribute("data-preview-state", state);
    if (state === "live") {
      overlay.hidden = true;
      overlay.className = "setup-state-overlay";
      overlay.textContent = "";
      return;
    }
    overlay.hidden = false;
    overlay.className = "setup-state-overlay is-" + state;
    overlay.innerHTML = icon(state === "error" ? "triangle-alert" : state === "loading" ? "loader-circle" : "inbox") +
      "<strong>" + copy.title + "</strong><p>" + copy.body + "</p>" +
      '<button class="btn" type="button" data-return-live>Return to live preview</button>';
    if (window.lucide && typeof window.lucide.createIcons === "function") window.lucide.createIcons();
  }

  function setupStateControl(control) {
    var targetId = control.getAttribute("data-setup-target");
    var flow = document.getElementById(targetId);
    if (!flow) return;

    control.addEventListener("click", function (event) {
      var button = event.target.closest("[data-setup-state]");
      if (!button) return;
      var state = button.getAttribute("data-setup-state");
      control.querySelectorAll("[data-setup-state]").forEach(function (item) {
        item.setAttribute("aria-selected", String(item === button));
      });
      applyPreview(flow, state);
    });

    flow.addEventListener("click", function (event) {
      if (!event.target.closest("[data-return-live]")) return;
      var live = control.querySelector('[data-setup-state="live"]');
      if (live) live.click();
    });
  }

  function normalizeCurrentNavigation() {
    var nav = document.querySelector(".product-nav");
    if (!nav) return;
    var current = window.location.pathname.replace(/\.html$/, "") || "/";
    if (current === "/voice-demo") current = "/voice/demo";
    nav.querySelectorAll("a").forEach(function (link) {
      var href = (link.getAttribute("href") || "").replace(/\.html$/, "");
      if (href === current) link.setAttribute("aria-current", "page");
      else link.removeAttribute("aria-current");
    });
  }

  function setupMobileNavigation() {
    var header = document.querySelector(".setup-page .product-header-inner");
    var nav = header && header.querySelector(".product-nav");
    if (!header || !nav || header.querySelector("[data-setup-mobile-menu]")) return;

    if (!nav.id) nav.id = "product-navigation-menu";
    var toggle = document.createElement("button");
    toggle.type = "button";
    toggle.className = "product-mobile-menu";
    toggle.setAttribute("data-setup-mobile-menu", "");
    toggle.setAttribute("aria-expanded", "false");
    toggle.setAttribute("aria-controls", nav.id);
    toggle.setAttribute("aria-label", "Open product navigation");
    toggle.innerHTML = icon("menu");
    header.insertBefore(toggle, nav.nextSibling);
    if (window.lucide && typeof window.lucide.createIcons === "function") window.lucide.createIcons();

    function close() {
      nav.classList.remove("is-mobile-open");
      toggle.setAttribute("aria-expanded", "false");
      toggle.setAttribute("aria-label", "Open product navigation");
      toggle.innerHTML = icon("menu");
      if (window.lucide && typeof window.lucide.createIcons === "function") window.lucide.createIcons();
    }

    toggle.addEventListener("click", function () {
      var isOpen = nav.classList.toggle("is-mobile-open");
      toggle.setAttribute("aria-expanded", String(isOpen));
      toggle.setAttribute("aria-label", isOpen ? "Close product navigation" : "Open product navigation");
      toggle.innerHTML = icon(isOpen ? "x" : "menu");
      if (window.lucide && typeof window.lucide.createIcons === "function") window.lucide.createIcons();
    });

    nav.addEventListener("click", function (event) {
      if (event.target.closest("a")) close();
    });

    document.addEventListener("keydown", function (event) {
      if (event.key === "Escape") close();
    });
  }

  document.addEventListener("DOMContentLoaded", function () {
    document.querySelectorAll("[data-setup-state-control]").forEach(setupStateControl);
    normalizeCurrentNavigation();
    setupMobileNavigation();
  });
})();
