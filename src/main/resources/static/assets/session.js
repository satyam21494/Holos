/**
 * The signed-in control in the product header, on every console page.
 *
 * Two things were missing before this existed. There was no way to sign out at all — the only
 * exit from a Basic-auth session was closing the browser. And no page could say who you were, so
 * every one of them asked you to type your workspace id into a field on arrival.
 *
 * This resolves both from `/api/session`, and publishes the answer as `window.holosSession` so the
 * console pages can stop asking. It is a promise, not a value: pages load this and their own
 * script in parallel, so whoever gets there second must be able to wait.
 */
(() => {
  const slots = document.querySelectorAll("[data-session-slot]");

  window.holosSession = fetch("/api/session", { headers: { Accept: "application/json" } })
    .then((response) => (response.ok ? response.json() : { authenticated: false }))
    .catch(() => ({ authenticated: false }));

  if (!slots.length) return;

  window.holosSession.then((session) => {
    slots.forEach((slot) => render(slot, session));
    window.lucide?.createIcons({ nodes: Array.from(slots) });
  });

  function render(slot, session) {
    slot.textContent = "";

    if (!session.authenticated) {
      const link = document.createElement("a");
      link.className = "btn btn-small";
      link.href = "/signin.html";
      link.textContent = "Sign in";
      slot.append(link);
      return;
    }

    const identity = document.createElement("span");
    identity.className = "product-user session-user";
    // The distinction is worth showing rather than flattening to a name: a workspace session is
    // scoped to exactly one tenant, a platform account can act across all of them, and which one
    // you are holding changes what the page in front of you is allowed to do.
    identity.title =
      session.kind === "workspace"
        ? "Signed in to this workspace. Pages are scoped to it."
        : "Internal Holos account. Not scoped to one workspace.";
    identity.innerHTML =
      '<i><i data-lucide="' +
      (session.kind === "workspace" ? "building-2" : "user-round") +
      '"></i></i>';

    const text = document.createElement("span");
    const name = document.createElement("strong");
    name.textContent = session.account;
    const kind = document.createElement("small");
    kind.textContent = session.kind === "workspace" ? "Workspace" : "Holos team";
    text.append(name, kind);
    identity.append(text);

    // A real form post, not a link: signing out is a state change, and a GET that ends your
    // session is the kind of thing a prefetcher or a link-scanner triggers for you.
    const form = document.createElement("form");
    form.method = "post";
    form.action = "/signout";
    form.className = "session-signout";
    const submit = document.createElement("button");
    submit.type = "submit";
    submit.className = "btn btn-small session-signout-button";
    submit.setAttribute("aria-label", "Sign out");
    submit.title = "Sign out";
    submit.innerHTML = '<i data-lucide="log-out" aria-hidden="true"></i><span class="sr-only">Sign out</span>';
    form.append(submit);

    slot.append(identity, form);
  }
})();

/**
 * The workspace bar on every console page, resolved once and the same way everywhere.
 *
 * A signed-in workspace session already names its tenant, so the bar stops being an input and
 * becomes a statement of fact — read-only, no Load button, labelled as coming from the sign-in.
 * A platform account genuinely can act across workspaces, so for those the bar stays exactly what
 * it was: ?tenant=, then the last one used, then whatever gets typed.
 */
window.holosResolveWorkspace = function (options) {
  var input = options.input;
  var load = options.load;
  if (!input || typeof load !== "function") return Promise.resolve(null);

  return window.holosSession.then(function (session) {
    if (session && session.tenantId) {
      input.value = session.tenantId;
      input.readOnly = true;
      input.setAttribute("aria-readonly", "true");

      var bar = input.closest(".tenant-bar");
      if (bar) {
        bar.classList.add("is-session-scoped");
        // The Load button and the "create a workspace" escape hatch both stop making sense once
        // the session has decided which workspace this is.
        bar.querySelectorAll("button, a").forEach(function (node) { node.hidden = true; });
        var badge = document.createElement("span");
        badge.className = "tenant-bar-source";
        badge.textContent = "from your sign-in";
        bar.append(badge);
      }

      load(session.tenantId);
      return session.tenantId;
    }

    var fromQuery = new URLSearchParams(window.location.search).get("tenant");
    var remembered = null;
    try { remembered = localStorage.getItem("holos-tenant"); } catch (e) { /* storage off */ }
    var initial = fromQuery || remembered;
    if (initial) { input.value = initial; load(initial); }
    return initial;
  });
};
