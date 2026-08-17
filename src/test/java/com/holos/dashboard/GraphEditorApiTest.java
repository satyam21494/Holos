package com.holos.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/** Same "redirect to a static page" shape {@link DashboardApiTest} already proves for the dashboard. */
@SpringBootTest
@AutoConfigureMockMvc
class GraphEditorApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesTheGraphEditorScaffoldPage() throws Exception {
        mockMvc.perform(get("/admin/graph-editor"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/graph-editor.html"));

        String page = mockMvc.perform(get("/graph-editor.html"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(page)
                .contains("Holos Graph Editor")
                .contains("/assets/graph-editor.js")
                .contains("/assets/graph-editor.css")
                .contains("graph-editor-root")
                .contains("Not yet wired to any agent's real");
    }

    @Test
    void servesTheBuiltGraphEditorBundle() throws Exception {
        mockMvc.perform(get("/assets/graph-editor.js"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/assets/graph-editor.css"))
                .andExpect(status().isOk());
    }
}
