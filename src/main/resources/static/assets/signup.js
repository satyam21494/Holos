/* Self-serve signup. POSTs to /api/v1/signup — the endpoint that has existed and been permitAll
   since Stage 8 but had no page calling it, so no business could create a workspace in a browser.
   See docs/frontend-gap-analysis.md. */
(function () {
  "use strict";

  var form = document.querySelector("#signup-form");
  if (!form) return;

  var submit = document.querySelector("#signup-submit");
  var note = document.querySelector("#signup-note");
  var reveal = document.querySelector("#key-reveal");
  var keyEl = document.querySelector("#api-key");
  var copyBtn = document.querySelector("#copy-key");
  var openConsole = document.querySelector("#open-console");

  // Mirrors SignupRequest's own bean-validation constraints, so the caller is told what is wrong
  // before a round trip rather than reading a 400 back. The server still validates — this never
  // replaces it, it just shortens the loop.
  var RULES = {
    tenantId: function (v) {
      if (!v) return "Enter a workspace ID.";
      if (!/^[a-z0-9][a-z0-9-]{1,78}[a-z0-9]$/.test(v)) {
        return "Use 3–80 characters: lowercase letters, numbers, and hyphens.";
      }
      return null;
    },
    displayName: function (v) {
      if (!v) return "Enter your company name.";
      if (v.length > 160) return "Keep this under 160 characters.";
      return null;
    },
    industry: function (v) { return v ? null : "Choose an industry."; },
    ownerEmail: function (v) {
      if (!v) return "Enter an owner email.";
      if (!/^[^@\s]+@[^@\s]+\.[^@\s]+$/.test(v)) return "Enter a valid email address.";
      return null;
    }
  };

  function fieldWrap(name) { return form.querySelector('[data-field="' + name + '"]'); }

  function showFieldError(name, message) {
    var wrap = fieldWrap(name);
    if (!wrap) return;
    wrap.classList.toggle("has-error", Boolean(message));
    var slot = wrap.querySelector(".error");
    if (slot) slot.textContent = message || "";
  }

  function validateField(name) {
    var input = form.elements[name];
    if (!input) return true;
    var message = RULES[name] ? RULES[name](input.value.trim()) : null;
    showFieldError(name, message);
    return !message;
  }

  // Validate on blur, not only on submit — a field tells you it is wrong while you are still
  // looking at it.
  Object.keys(RULES).forEach(function (name) {
    var input = form.elements[name];
    if (!input) return;
    input.addEventListener("blur", function () { validateField(name); });
    input.addEventListener("input", function () {
      if (fieldWrap(name).classList.contains("has-error")) validateField(name);
    });
  });

  function setNote(kind, message) {
    if (!message) { note.hidden = true; return; }
    note.hidden = false;
    note.className = "note is-" + kind;
    note.textContent = message;
  }

  form.addEventListener("submit", function (event) {
    event.preventDefault();

    var valid = Object.keys(RULES).every(function (name) { return validateField(name); });
    if (!valid) {
      setNote("err", "Fix the highlighted fields, then create the workspace.");
      var firstBad = form.querySelector(".has-error input, .has-error select");
      if (firstBad) firstBad.focus();
      return;
    }

    // persona / expectedMonthlyCallVolume are the only two optional fields on this form — an
    // empty <select> becomes null, not an empty string, so the backend treats "skipped" and
    // "never asked" identically rather than persisting a blank enum value.
    var payload = {
      tenantId: form.elements.tenantId.value.trim(),
      displayName: form.elements.displayName.value.trim(),
      industry: form.elements.industry.value,
      ownerEmail: form.elements.ownerEmail.value.trim(),
      persona: form.elements.persona.value || null,
      expectedMonthlyCallVolume: form.elements.expectedMonthlyCallVolume.value || null
    };

    submit.disabled = true;
    setNote("busy", "Creating your workspace…");

    fetch("/api/v1/signup", {
      method: "POST",
      headers: { "Content-Type": "application/json", Accept: "application/json" },
      body: JSON.stringify(payload)
    })
      .then(function (response) {
        return response.json().catch(function () { return null; }).then(function (body) {
          if (!response.ok) {
            throw new Error((body && (body.detail || body.message)) || "Signup failed with status " + response.status);
          }
          return body;
        });
      })
      .then(function (body) {
        setNote("ok", "Workspace " + payload.tenantId + " is ready.");
        form.querySelector(".btn-row").hidden = true;
        if (body && body.apiKey) {
          keyEl.textContent = body.apiKey;
          reveal.hidden = false;
        }
        try { localStorage.setItem("holos-tenant", payload.tenantId); } catch (e) { /* storage off */ }
        openConsole.setAttribute("href", "/console?tenant=" + encodeURIComponent(payload.tenantId));
      })
      .catch(function (error) {
        setNote("err", error.message);
        submit.disabled = false;
      });
  });

  if (copyBtn) {
    copyBtn.addEventListener("click", function () {
      var text = keyEl.textContent || "";
      var done = function () {
        copyBtn.textContent = "Copied";
        window.setTimeout(function () { copyBtn.textContent = "Copy key"; }, 1600);
      };
      if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(done, function () { copyBtn.textContent = "Press Ctrl+C"; });
      } else {
        copyBtn.textContent = "Press Ctrl+C";
      }
    });
  }
})();
