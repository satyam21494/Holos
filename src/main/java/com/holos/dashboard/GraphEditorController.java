package com.holos.dashboard;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the graph editor shell — same redirect-to-static-page shape as
 * {@link DashboardController#dashboard()}.
 *
 * <p>The page this serves is no longer a scaffold. It is a real React Flow canvas wired to
 * {@code AgentController}'s tenant-scoped read/write API (see {@code console/src/api.ts}) — it
 * lists agents, creates them, loads and authors {@code CONVERSATION_FLOW} versions, and promotes
 * them. This javadoc previously said it was "wired to nothing persistent," which stopped being
 * true two slices ago and was found stale during the 2026-08-20 frontend audit.
 *
 * <p>Access moved in that same audit: the route is no longer operator-only. It now admits
 * {@code TENANT_ADMIN}/{@code AGENT_DESIGNER} — the roles that already held the underlying API —
 * so the customer this editor was built for can actually open it. See {@code SecurityConfig}.
 */
@Controller
public class GraphEditorController {

    @GetMapping("/admin/graph-editor")
    public String graphEditor() {
        return "redirect:/graph-editor.html";
    }
}
