/* Shared, dependency-free navigation for every signed-in Holos surface. */
(function () {
  "use strict";

  var routes = [
    { href: "/dashboard.html", icon: "layout-dashboard", label: "Dashboard" },
    { href: "/console.html", icon: "phone-outgoing", label: "Setup" },
    { href: "/knowledge.html", icon: "book-open", label: "Knowledge" },
    { href: "/operations.html", icon: "activity", label: "Operations" },
    { href: "/sms-registration.html", icon: "message-square", label: "SMS" },
    { href: "/integrations.html", icon: "plug", label: "Integrations" },
    { href: "/settings.html", icon: "settings", label: "Settings" },
    { href: "/graph-editor.html", icon: "workflow", label: "Agent builder" },
    { href: "/voice-demo.html", icon: "audio-lines", label: "Voice lab" },
    { href: "/api-docs.html", icon: "braces", label: "API" }
  ];

  function currentPath() {
    var path = window.location.pathname.replace(/\.html$/, "") || "/";
    return path;
  }

  function routeMarkup(route, path) {
    var routePath = route.href.replace(/\.html$/, "");
    var current = routePath === path ? ' aria-current="page"' : "";
    return '<a href="' + route.href + '"' + current + '><i data-lucide="' + route.icon + '" aria-hidden="true"></i><span>' + route.label + "</span></a>";
  }

  function refreshIcons() {
    if (window.lucide && typeof window.lucide.createIcons === "function") {
      window.lucide.createIcons();
    }
  }

  function normalizeNavigation() {
    var path = currentPath();
    document.querySelectorAll(".workspace-page .product-nav").forEach(function (nav) {
      nav.innerHTML = routes.map(function (route) { return routeMarkup(route, path); }).join("");
    });
    refreshIcons();
  }

  function createMenuButton(header, nav) {
    var existing = header.querySelector(".product-mobile-menu");
    if (existing) return existing;
    if (!nav.id) nav.id = "product-navigation";

    var button = document.createElement("button");
    button.type = "button";
    button.className = "product-mobile-menu";
    button.setAttribute("aria-controls", nav.id);
    button.setAttribute("aria-expanded", "false");
    button.setAttribute("aria-label", "Open product navigation");
    button.innerHTML = '<i data-lucide="menu" aria-hidden="true"></i>';
    header.insertBefore(button, nav.nextSibling);
    return button;
  }

  function setupMobileNavigation() {
    document.querySelectorAll(".workspace-page .product-header-inner").forEach(function (header) {
      var nav = header.querySelector(".product-nav");
      if (!nav || nav.dataset.workspaceMenuBound === "true") return;
      nav.dataset.workspaceMenuBound = "true";
      var button = createMenuButton(header, nav);

      // Setup routes already supply this exact interaction through setup-shell.js.
      // Reusing its button avoids binding two click handlers that toggle the same nav.
      if (button.hasAttribute("data-setup-mobile-menu")) return;

      function setOpen(open) {
        nav.classList.toggle("is-mobile-open", open);
        button.setAttribute("aria-expanded", String(open));
        button.setAttribute("aria-label", open ? "Close product navigation" : "Open product navigation");
        button.innerHTML = '<i data-lucide="' + (open ? "x" : "menu") + '" aria-hidden="true"></i>';
        refreshIcons();
      }

      button.addEventListener("click", function () {
        setOpen(!nav.classList.contains("is-mobile-open"));
      });

      nav.addEventListener("click", function (event) {
        if (event.target.closest("a")) setOpen(false);
      });

      document.addEventListener("keydown", function (event) {
        if (event.key === "Escape" && nav.classList.contains("is-mobile-open")) {
          setOpen(false);
          button.focus();
        }
      });
    });
    refreshIcons();
  }

  document.addEventListener("DOMContentLoaded", function () {
    normalizeNavigation();
    setupMobileNavigation();
  });
})();
