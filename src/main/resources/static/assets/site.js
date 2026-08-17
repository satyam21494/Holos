(function () {
  "use strict";

  const menuButton = document.querySelector("[data-nav-toggle]");
  const navLinks = document.querySelector("[data-nav-links]");
  const navMenus = Array.from(document.querySelectorAll("[data-nav-menu]"));

  function closeNavMenus(except) {
    navMenus.forEach((menu) => {
      if (menu === except) {
        return;
      }
      menu.classList.remove("is-open");
      menu.querySelector("[data-nav-menu-trigger]")?.setAttribute("aria-expanded", "false");
    });
  }

  navMenus.forEach((menu) => {
    const trigger = menu.querySelector("[data-nav-menu-trigger]");
    if (!trigger) {
      return;
    }

    trigger.addEventListener("click", () => {
      const isOpen = menu.classList.toggle("is-open");
      closeNavMenus(isOpen ? menu : null);
      trigger.setAttribute("aria-expanded", String(isOpen));
    });
  });

  document.addEventListener("click", (event) => {
    if (!event.target.closest("[data-nav-menu]")) {
      closeNavMenus(null);
    }
  });

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape") {
      closeNavMenus(null);
    }
  });

  if (menuButton && navLinks) {
    menuButton.addEventListener("click", () => {
      const isOpen = navLinks.classList.toggle("is-open");
      menuButton.setAttribute("aria-expanded", String(isOpen));
      document.body.classList.toggle("menu-open", isOpen);
    });

    navLinks.addEventListener("click", (event) => {
      if (!event.target.closest("a")) {
        return;
      }
      navLinks.classList.remove("is-open");
      menuButton.setAttribute("aria-expanded", "false");
      document.body.classList.remove("menu-open");
      closeNavMenus(null);
    });
  }

  document.querySelectorAll("[data-year]").forEach((element) => {
    element.textContent = String(new Date().getFullYear());
  });

  const themeToggles = Array.from(document.querySelectorAll("[data-theme-toggle]"));
  if (themeToggles.length) {
    const applyThemeLabel = (isLight) => {
      themeToggles.forEach((button) => {
        button.setAttribute("aria-label", isLight ? "Switch to dark mode" : "Switch to light mode");
        button.setAttribute("aria-pressed", String(isLight));
      });
    };
    applyThemeLabel(document.documentElement.getAttribute("data-theme") === "light");

    themeToggles.forEach((button) => {
      button.addEventListener("click", () => {
        const isLight = document.documentElement.getAttribute("data-theme") === "light";
        const next = isLight ? "dark" : "light";
        if (next === "light") {
          document.documentElement.setAttribute("data-theme", "light");
        } else {
          document.documentElement.removeAttribute("data-theme");
        }
        try {
          localStorage.setItem("holos-theme", next);
        } catch (e) {
          // Private browsing / storage disabled: theme still applies for this page view.
        }
        applyThemeLabel(next === "light");
      });
    });
  }

  if (window.lucide) {
    window.lucide.createIcons({
      attrs: {
        "aria-hidden": "true",
        "stroke-width": 1.7
      }
    });
  }
})();
