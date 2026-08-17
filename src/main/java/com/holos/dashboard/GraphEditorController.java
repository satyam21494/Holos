package com.holos.dashboard;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the Stage 5 graph editor shell — same redirect-to-static-page shape as
 * {@link DashboardController#dashboard()}. Deliberately just a page route: there is no
 * {@code agent_version.graph} read/write API yet for the editor to call, so the page it serves is
 * an honest UI scaffold (a working React Flow canvas, wired to nothing persistent) rather than a
 * feature pretending to be finished. Wiring it to real data is the next slice, not this one.
 */
@Controller
public class GraphEditorController {

    @GetMapping("/admin/graph-editor")
    public String graphEditor() {
        return "redirect:/graph-editor.html";
    }
}
