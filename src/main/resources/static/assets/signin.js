/**
 * The sign-in page.
 *
 * Both modes post the same two fields to the same URL. That is not a shortcut — the server runs a
 * provider chain (built-in accounts, then workspace API keys), so which mode you picked genuinely
 * does not change what gets sent. The tabs relabel the form for the person filling it in, and
 * nothing more; treating them as two endpoints would invent a distinction the backend does not make.
 */
(() => {
  const form = document.getElementById("signin-form");
  if (!form) return;

  const MODES = {
    workspace: {
      account: {
        label: "Workspace ID",
        placeholder: "acme-bank",
        hint: "The id you chose at signup. It appears in every API path.",
        autocomplete: "organization",
      },
      secret: {
        label: "API key",
        placeholder: "hlk_…",
        hint:
          "The key shown once when you created the workspace, or any key you have issued since in " +
          "Settings. Revoking that key signs this session out.",
        autocomplete: "current-password",
      },
    },
    platform: {
      account: {
        label: "Username",
        placeholder: "admin",
        hint: "A built-in Holos account, not a workspace.",
        autocomplete: "username",
      },
      secret: {
        label: "Password",
        placeholder: "••••••",
        hint: "Configured under agent.security.users.",
        autocomplete: "current-password",
      },
    },
  };

  const account = document.getElementById("account");
  const secret = document.getElementById("secret");
  const labels = {
    account: document.querySelector("[data-signin-label-account]"),
    secret: document.querySelector("[data-signin-label-secret]"),
  };
  const hints = {
    account: document.querySelector("[data-signin-hint-account]"),
    secret: document.querySelector("[data-signin-hint-secret]"),
  };
  const alts = {
    workspace: document.querySelector("[data-signin-alt-workspace]"),
    platform: document.querySelector("[data-signin-alt-platform]"),
  };
  const tabs = Array.from(document.querySelectorAll("[data-signin-mode]"));

  function apply(mode) {
    const config = MODES[mode];
    if (!config) return;

    for (const field of ["account", "secret"]) {
      const input = field === "account" ? account : secret;
      input.placeholder = config[field].placeholder;
      input.setAttribute("autocomplete", config[field].autocomplete);
      if (labels[field]) labels[field].textContent = config[field].label;
      if (hints[field]) hints[field].textContent = config[field].hint;
    }

    tabs.forEach((tab) => {
      const isCurrent = tab.dataset.signinMode === mode;
      tab.setAttribute("aria-selected", String(isCurrent));
      tab.tabIndex = isCurrent ? 0 : -1;
    });
    for (const [key, node] of Object.entries(alts)) {
      if (node) node.hidden = key !== mode;
    }
    try {
      localStorage.setItem("holos-signin-mode", mode);
    } catch (e) {
      /* private browsing; the default mode is still correct */
    }
  }

  tabs.forEach((tab) => {
    tab.addEventListener("click", () => {
      apply(tab.dataset.signinMode);
      account.focus();
    });
  });

  // Arrow-key movement between tabs, which the tablist role promises to anyone using a keyboard.
  document.querySelector(".signin-modes")?.addEventListener("keydown", (event) => {
    const index = tabs.indexOf(document.activeElement);
    if (index < 0) return;
    const step = event.key === "ArrowRight" ? 1 : event.key === "ArrowLeft" ? -1 : 0;
    if (!step) return;
    event.preventDefault();
    const next = tabs[(index + step + tabs.length) % tabs.length];
    next.focus();
    apply(next.dataset.signinMode);
  });

  const params = new URLSearchParams(window.location.search);
  const error = document.getElementById("signin-error");
  const signedOut = document.getElementById("signin-signedout");

  if (params.has("error") && error) {
    // Spring reports one failure for every cause, and that is the right behaviour to keep: saying
    // "no such workspace" versus "wrong key" tells an attacker which workspace ids are real.
    error.textContent =
      "That did not match. Check the workspace id and key, or switch to the Holos team tab if " +
      "you are signing in with an internal account.";
    error.hidden = false;
  }
  if (params.has("signedout") && signedOut) signedOut.hidden = false;

  let startingMode = "workspace";
  try {
    const remembered = localStorage.getItem("holos-signin-mode");
    if (remembered && MODES[remembered]) startingMode = remembered;
  } catch (e) {
    /* default stands */
  }
  apply(startingMode);
})();
