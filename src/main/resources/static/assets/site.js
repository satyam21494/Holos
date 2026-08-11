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

  if (window.lucide) {
    window.lucide.createIcons({
      attrs: {
        "aria-hidden": "true",
        "stroke-width": 1.7
      }
    });
  }
})();
