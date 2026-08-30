/* Holos authenticated material runtime: classification, roles, tint, input capability, and seams. */
(function () {
  "use strict";

  var structuralSelectors = [
    ".product-header-inner",
    ".ops-sidebar",
    ".operate-rail",
    ".voice-session-rail",
    ".voice-settings",
    ".agent-sidebar",
    ".api-sidebar",
    ".live-list-panel",
    ".session-inspector",
    ".ops-mobile-nav",
    ".metric-cell",
    ".ops-panel",
    ".operate-panel",
    ".billing-plan-card",
    ".billing-reliability-card",
    ".billing-panel",
    ".quota-card",
    ".model-card",
    ".models-card",
    ".provider-card",
    ".conversation-panel",
    ".inbox-list-panel",
    ".live-detail",
    ".live-panel",
    ".live-metric",
    ".vibe-studio",
    ".kb-list-panel",
    ".kb-detail",
    "details.step",
    ".dlt-card",
    ".conductor-card",
    ".onboarding-checklist",
    ".call-path",
    ".api-code-surface",
    ".api-base-url",
    ".endpoint-list article",
    ".event-stream",
    ".telephony-card",
    ".graph-editor-tools-panel",
    ".vibe-review"
  ];

  var controlGroupSelectors = [
    ".setup-context-tools",
    ".tenant-bar",
    ".setup-state-switch",
    ".operate-state-switch",
    ".operate-context-bar",
    ".ops-panel-toolbar",
    ".ops-actions",
    ".inbox-toolbar",
    ".channel-tabs",
    ".voice-commandbar",
    ".voice-controls",
    ".composer-actions",
    ".live-controls",
    ".billing-workspace",
    ".plan-actions",
    ".graph-editor-toolbar",
    ".react-flow__controls",
    ".dialog-actions",
    ".product-segmented",
    ".trigger-bar"
  ];

  var overlaySelectors = [
    "dialog",
    ".session-dialog",
    ".modal",
    "[role='dialog']",
    ".node-inspector",
    ".graph-editor-inspector",
    ".test-panel",
    ".simulation-panel",
    ".status-toast",
    ".onboarding-card",
    ".shortcuts-card",
    ".react-flow__minimap",
    ".voice-media-overlay",
    ".popover",
    ".command-palette"
  ];

  var interactiveSelectors = [
    ".product-button",
    ".product-icon-button",
    ".btn",
    ".btn-sm",
    ".icon-button",
    ".theme-toggle",
    ".product-mobile-menu",
    ".prompt-button",
    ".vibe-icon-button"
  ];

  var primarySelector = [
    ".product-button--signal",
    ".btn-primary",
    ".graph-editor-toolbar-primary",
    ".sidebar-primary",
    ".vibe-generate-button",
    ".vibe-apply-button",
    ".onboarding-primary"
  ].join(",");

  var modalViewSelector = "dialog[open], [role='dialog'][aria-modal='true']:not([hidden]), .onboarding-card, .shortcuts-card";
  var childControlSelector = "button, a, input, select, textarea, summary, [role='button'], [role='tab']";
  var contentControlAncestorSelector = [
    "form",
    "table",
    ".product-panel:not(.glass-surface)",
    ".metric-cell",
    ".ops-panel",
    ".operate-panel",
    ".transcript",
    ".conversation-panel",
    ".api-main",
    ".vibe-studio",
    "details.step"
  ].join(",");
  var scrollSelectors = [
    ".table-scroll",
    ".table-wrap",
    ".tablewrap",
    ".operate-table-wrap",
    ".session-list",
    ".transcript-list",
    ".call-list",
    ".ops-sidebar",
    ".operate-rail",
    ".voice-session-rail",
    ".agent-sidebar",
    ".api-sidebar",
    ".live-list-panel"
  ];
  var tableScrollSelector = ".table-scroll, .table-wrap, .tablewrap, .operate-table-wrap";

  var pointerFrame = 0;
  var pointerTarget = null;
  var pointerX = 0;
  var pointerY = 0;
  var documentScrollFrame = 0;
  var finePointerQuery = window.matchMedia("(hover: hover) and (pointer: fine)");
  var reducedMotionQuery = window.matchMedia("(prefers-reduced-motion: reduce)");

  function queryAll(selectors, root) {
    var scope = root && root.querySelectorAll ? root : document;
    var nodes = [];
    selectors.forEach(function (selector) {
      if (scope instanceof Element && scope.matches(selector)) nodes.push(scope);
      scope.querySelectorAll(selector).forEach(function (node) {
        if (nodes.indexOf(node) === -1) nodes.push(node);
      });
    });
    return nodes;
  }

  function hasMaterialAncestor(node) {
    return Boolean(node.parentElement && node.parentElement.closest(".glass-surface"));
  }

  function markChildren(surface) {
    surface.querySelectorAll(childControlSelector).forEach(function (child) {
      if (child.closest(".glass-surface") === surface) child.classList.add("glass-child");
    });
  }

  function markSurface(node, type) {
    if (!(node instanceof HTMLElement)) return;
    if (hasMaterialAncestor(node)) {
      node.classList.add("glass-child");
      return;
    }

    var clear = node.dataset.glassVariant === "clear" && node.dataset.glassOverMedia === "true";
    node.classList.add("glass-surface", type);
    node.classList.toggle("glass-clear", clear);
    node.dataset.glassVariant = clear ? "clear" : "regular";
    node.dataset.glassPointer = "true";
    markChildren(node);
  }

  // An icon-only button (e.g. a "×" glyph) can have meaningful intent only in its
  // aria-label, not its visible text. Match keyword regexes against both candidate
  // strings independently -- never concatenate them, since an anchored ^-regex would
  // then only ever see whichever string happens to come first.
  function buttonTextCandidates(node) {
    var label = (node.getAttribute("aria-label") || "").trim().toLowerCase();
    var text = (node.textContent || "").replace(/\s+/g, " ").trim().toLowerCase();
    return [label, text];
  }

  function matchesEither(candidates, pattern) {
    return candidates.some(function (candidate) { return pattern.test(candidate); });
  }

  function inferButtonRole(node) {
    var explicit = node.dataset.lgButtonRole;
    if (explicit) return explicit;

    var candidates = buttonTextCandidates(node);
    var destructivePattern = /^(delete|remove|release|revoke|terminate|hang up|end call)(\b|$)/;
    var destructive = node.matches(".danger, .btn-danger, .node-inspector-delete, [data-destructive='true']") ||
      matchesEither(candidates, destructivePattern);
    if (destructive) return "destructive";
    var cancelPattern = /^(cancel|dismiss)$/;
    if (node.value === "cancel" || matchesEither(candidates, cancelPattern)) return "cancel";
    if (node.matches(primarySelector)) return "primary";
    return "normal";
  }

  function assignButtonRoles(root) {
    var scope = root && root.querySelectorAll ? root : document;
    var buttons = [];
    if (scope instanceof Element && scope.matches("button, [role='button']")) buttons.push(scope);
    scope.querySelectorAll("button, [role='button']").forEach(function (button) { buttons.push(button); });
    buttons.forEach(function (button) {
      var role = inferButtonRole(button);
      button.dataset.lgButtonRole = role;
      if (role === "destructive") button.removeAttribute("data-lg-tint-reserved");
    });
  }

  function isVisible(node) {
    if (!(node instanceof HTMLElement) || node.hidden || node.closest("[hidden], [aria-hidden='true']")) return false;
    var dialog = node.closest("dialog");
    if (dialog && !dialog.open) return false;
    var style = window.getComputedStyle(node);
    return style.display !== "none" && style.visibility !== "hidden" && node.getClientRects().length > 0;
  }

  function belongsToView(node, view) {
    var modal = node.closest(modalViewSelector);
    return view === document.body ? !modal : modal === view;
  }

  function reserveTintForView(view) {
    var candidates = Array.prototype.filter.call(
      view.querySelectorAll("[data-lg-button-role='primary']"),
      function (candidate) { return belongsToView(candidate, view); }
    );

    candidates.forEach(function (candidate) { candidate.removeAttribute("data-lg-tint-reserved"); });
    var priority = candidates.find(function (candidate) {
      return candidate.dataset.lgTintPriority === "true" && isVisible(candidate);
    });
    var selected = priority || candidates.find(function (candidate) {
      return isVisible(candidate) && !candidate.disabled && candidate.getAttribute("aria-disabled") !== "true";
    });
    if (selected) selected.dataset.lgTintReserved = "true";
  }

  function reserveTints() {
    reserveTintForView(document.body);
    document.querySelectorAll(modalViewSelector).forEach(function (view) {
      if (isVisible(view)) reserveTintForView(view);
    });
  }

  function setMobileMenuOpen(nav, button, open) {
    nav.classList.toggle("is-mobile-open", open);
    button.setAttribute("aria-expanded", String(open));
    button.setAttribute("aria-label", open ? "Close product navigation" : "Open product navigation");
    button.innerHTML = '<i data-lucide="' + (open ? "x" : "menu") + '" aria-hidden="true"></i>';
    if (window.lucide && typeof window.lucide.createIcons === "function") window.lucide.createIcons();
  }

  function ensureMobileMenu(toolbar) {
    var nav = toolbar.querySelector(":scope > .product-nav");
    if (!nav) return null;
    if (!nav.id) nav.id = "product-navigation";
    var button = toolbar.querySelector(":scope > .product-mobile-menu, .lg-product-header-trailing > .product-mobile-menu");
    var created = false;
    if (!button) {
      button = document.createElement("button");
      button.type = "button";
      button.className = "product-mobile-menu";
      button.innerHTML = '<i data-lucide="menu" aria-hidden="true"></i>';
      toolbar.insertBefore(button, nav.nextSibling);
      created = true;
    }
    button.setAttribute("data-setup-mobile-menu", "");
    button.setAttribute("aria-controls", nav.id);
    if (!button.hasAttribute("aria-expanded")) button.setAttribute("aria-expanded", "false");
    if (!button.hasAttribute("aria-label")) button.setAttribute("aria-label", "Open product navigation");
    if (button.dataset.lgMobileMenuBound !== "true") {
      button.dataset.lgMobileMenuBound = "true";
      button.addEventListener("click", function () {
        setMobileMenuOpen(nav, button, !nav.classList.contains("is-mobile-open"));
      });
      nav.addEventListener("click", function () { setMobileMenuOpen(nav, button, false); });
    }
    if (created && window.lucide && typeof window.lucide.createIcons === "function") window.lucide.createIcons();
    return button;
  }

  function normalizeToolbars(root) {
    var toolbars = queryAll([".product-header-inner"], root);
    if (root instanceof Element) {
      var ancestorToolbar = root.closest(".product-header-inner");
      if (ancestorToolbar && toolbars.indexOf(ancestorToolbar) === -1) toolbars.push(ancestorToolbar);
    }
    toolbars.forEach(function (toolbar) {
      var ensuredMenu = ensureMobileMenu(toolbar);
      var productNav = toolbar.querySelector(":scope > .product-nav");
      if (productNav) {
        productNav.querySelectorAll("a").forEach(function (link) {
          var labelNode = link.querySelector("span");
          var label = (labelNode ? labelNode.textContent : link.textContent).trim();
          if (label && !link.hasAttribute("aria-label")) link.setAttribute("aria-label", label);
          if (label && !link.hasAttribute("title")) link.setAttribute("title", label);
        });
      }
      var meta = toolbar.querySelector(":scope > .product-header-meta");
      var trailing = toolbar.querySelector(":scope > .lg-product-header-trailing");
      if (meta && !trailing) {
        trailing = document.createElement("div");
        trailing.className = "lg-product-header-trailing";
        toolbar.insertBefore(trailing, meta);
        trailing.appendChild(meta);
      }
      var mobileMenu = ensuredMenu || toolbar.querySelector(":scope > .product-mobile-menu");
      if (mobileMenu && trailing && (mobileMenu.parentElement !== trailing || mobileMenu !== trailing.firstElementChild)) {
        trailing.insertBefore(mobileMenu, trailing.firstChild);
      }

      toolbar.dataset.lgToolbar = "three-zone";
      if (toolbar.children[0]) toolbar.children[0].dataset.lgToolbarZone = "leading";
      if (toolbar.children[1]) toolbar.children[1].dataset.lgToolbarZone = "center";
      if (toolbar.children[2]) toolbar.children[2].dataset.lgToolbarZone = "trailing";
    });
  }

  function classify(root) {
    if (!document.body || !document.body.classList.contains("product-page")) return;

    queryAll(structuralSelectors, root).forEach(function (node) { markSurface(node, "glass-structural"); });
    queryAll(overlaySelectors, root).forEach(function (node) { markSurface(node, "glass-overlay"); });
    queryAll(controlGroupSelectors, root).forEach(function (node) { markSurface(node, "glass-control-group"); });

    queryAll(interactiveSelectors, root).forEach(function (node) {
      if (node.closest(".glass-surface")) {
        node.classList.add("glass-child");
        return;
      }
      var role = inferButtonRole(node);
      if (role === "destructive" || role === "cancel" || node.closest(contentControlAncestorSelector)) {
        node.classList.remove("glass-interactive");
        return;
      }
      if (node.matches(primarySelector)) return;
      node.classList.add("glass-interactive");
      node.dataset.glassPointer = "true";
    });

    normalizeToolbars(root);
    assignButtonRoles(root);
    setupScrollEdges(root);
    setupPopovers(root);
    reserveTints();
    document.body.dataset.liquidGlassReady = "true";
  }

  function paintPointer() {
    pointerFrame = 0;
    if (!pointerTarget || !pointerTarget.isConnected || !finePointerQuery.matches || reducedMotionQuery.matches) return;
    var rect = pointerTarget.getBoundingClientRect();
    if (!rect.width || !rect.height) return;
    pointerTarget.style.setProperty("--lg-pointer-x", ((pointerX - rect.left) / rect.width * 100).toFixed(2) + "%");
    pointerTarget.style.setProperty("--lg-pointer-y", ((pointerY - rect.top) / rect.height * 100).toFixed(2) + "%");
  }

  function onPointerMove(event) {
    if (!finePointerQuery.matches || reducedMotionQuery.matches || event.pointerType === "touch") return;
    var target = event.target.closest("[data-glass-pointer='true']");
    if (!target) return;
    if (pointerTarget && pointerTarget !== target) pointerTarget.classList.remove("is-glass-hovered");
    pointerTarget = target;
    pointerX = event.clientX;
    pointerY = event.clientY;
    pointerTarget.classList.add("is-glass-hovered");
    if (!pointerFrame) pointerFrame = requestAnimationFrame(paintPointer);
  }

  function onPointerOut(event) {
    var surface = event.target.closest("[data-glass-pointer='true']");
    if (!surface || (event.relatedTarget && surface.contains(event.relatedTarget))) return;
    surface.classList.remove("is-glass-hovered");
    surface.style.removeProperty("--lg-pointer-x");
    surface.style.removeProperty("--lg-pointer-y");
    if (pointerTarget === surface) pointerTarget = null;
  }

  function clearPointerState() {
    document.body.dataset.lgHoverCapable = finePointerQuery.matches && !reducedMotionQuery.matches ? "true" : "false";
    if (finePointerQuery.matches && !reducedMotionQuery.matches) return;
    document.querySelectorAll(".is-glass-hovered").forEach(function (surface) {
      surface.classList.remove("is-glass-hovered");
      surface.style.removeProperty("--lg-pointer-x");
      surface.style.removeProperty("--lg-pointer-y");
    });
    pointerTarget = null;
  }

  function updateScrollHost(host) {
    host.classList.toggle("is-lg-scrolled", host.scrollTop > 2);
  }

  function bindScrollHost(host) {
    if (!(host instanceof HTMLElement) || host.dataset.lgScrollBound === "true") return;
    host.dataset.lgScrollBound = "true";
    host.classList.add("lg-scroll-host");
    if (host.matches(tableScrollSelector) && !host.querySelector(":scope > .lg-scroll-edge")) {
      var edge = document.createElement("span");
      edge.className = "lg-scroll-edge";
      edge.setAttribute("aria-hidden", "true");
      host.insertBefore(edge, host.firstChild);
    }
    host.addEventListener("scroll", function () { updateScrollHost(host); }, { passive: true });
    updateScrollHost(host);
  }

  function setupScrollEdges(root) {
    queryAll(scrollSelectors, root).forEach(bindScrollHost);
  }

  function updateDocumentScroll() {
    documentScrollFrame = 0;
    document.body.classList.toggle("is-lg-document-scrolled", window.scrollY > 2);
  }

  function onDocumentScroll() {
    if (!documentScrollFrame) documentScrollFrame = requestAnimationFrame(updateDocumentScroll);
  }

  function closePopover(details, restoreFocus) {
    if (!(details instanceof HTMLDetailsElement) || !details.open) return;
    details.open = false;
    var summary = details.querySelector("summary");
    if (summary) {
      summary.setAttribute("aria-expanded", "false");
      if (restoreFocus) summary.focus();
    }
  }

  function setupPopover(details) {
    if (!(details instanceof HTMLDetailsElement) || details.dataset.lgPopoverBound === "true") return;
    details.dataset.lgPopoverBound = "true";
    var summary = details.querySelector("summary");
    if (summary) summary.setAttribute("aria-expanded", String(details.open));
    details.addEventListener("toggle", function () {
      if (summary) summary.setAttribute("aria-expanded", String(details.open));
    });
  }

  function setupPopovers(root) {
    queryAll(["details[data-lg-popover]"], root).forEach(setupPopover);
  }

  function onDocumentKeydown(event) {
    if (event.key !== "Escape") return;
    var open = document.querySelector("details[data-lg-popover][open]");
    if (open) {
      event.preventDefault();
      closePopover(open, true);
      return;
    }
    var mobileButton = document.querySelector(".product-mobile-menu[aria-expanded='true']");
    if (mobileButton) {
      var nav = document.getElementById(mobileButton.getAttribute("aria-controls"));
      if (nav) {
        event.preventDefault();
        setMobileMenuOpen(nav, mobileButton, false);
        mobileButton.focus();
      }
    }
  }

  function onDocumentPointerDown(event) {
    document.querySelectorAll("details[data-lg-popover][open]").forEach(function (details) {
      if (!details.contains(event.target)) closePopover(details, false);
    });
  }

  function boot() {
    if (!document.body.classList.contains("product-page")) return;
    document.documentElement.classList.add("liquid-glass-document");
    classify(document);
    clearPointerState();
    updateDocumentScroll();

    document.addEventListener("pointermove", onPointerMove, { passive: true });
    document.addEventListener("pointerout", onPointerOut, { passive: true });
    document.addEventListener("pointerdown", onDocumentPointerDown, { passive: true });
    document.addEventListener("keydown", onDocumentKeydown);
    document.addEventListener("click", reserveTints);
    document.addEventListener("change", reserveTints);
    window.addEventListener("scroll", onDocumentScroll, { passive: true });
    window.addEventListener("resize", function () {
      document.querySelectorAll(".lg-scroll-host").forEach(updateScrollHost);
      reserveTints();
    }, { passive: true });
    finePointerQuery.addEventListener("change", clearPointerState);
    reducedMotionQuery.addEventListener("change", clearPointerState);

    // Batch classification per microtask instead of per mutation record. React can fire
    // many mutation callbacks in quick succession (dragging nodes, adding edges); a
    // synchronous classify() per added node would repeat overlapping querySelectorAll work
    // for every one of them. Collect unique roots and flush once via queueMicrotask rather
    // than requestAnimationFrame -- rAF is throttled/paused while the document is hidden
    // (a backgrounded tab), which would silently stop classification for anything added
    // while the user is on another tab; a microtask always runs promptly regardless of
    // visibility, so mutations still get classified on time either way.
    var pendingRoots = [];
    var pendingFlushQueued = false;
    var pendingTintRefresh = false;

    function flushPendingClassification() {
      pendingFlushQueued = false;
      var roots = pendingRoots;
      pendingRoots = [];
      roots = roots.filter(function (node, index) {
        if (!node.isConnected) return false;
        return !roots.some(function (other, otherIndex) {
          return otherIndex !== index && other !== node && other.contains(node);
        });
      });
      roots.forEach(function (node) { classify(node); });
      if (pendingTintRefresh) {
        pendingTintRefresh = false;
        reserveTints();
      }
    }

    var observer = new MutationObserver(function (mutations) {
      mutations.forEach(function (mutation) {
        mutation.addedNodes.forEach(function (node) {
          if (node instanceof HTMLElement) pendingRoots.push(node);
        });
        if (mutation.type === "attributes") pendingTintRefresh = true;
      });
      if ((pendingRoots.length || pendingTintRefresh) && !pendingFlushQueued) {
        pendingFlushQueued = true;
        queueMicrotask(flushPendingClassification);
      }
    });
    observer.observe(document.body, {
      childList: true,
      subtree: true,
      attributes: true,
      attributeFilter: ["disabled", "hidden", "open", "aria-hidden"]
    });

    window.holosLiquidGlass = {
      refresh: function () { classify(document); },
      reserveTints: reserveTints
    };
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", boot, { once: true });
  } else {
    boot();
  }
})();
