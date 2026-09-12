package com.holos.agent;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class TemplateSetupApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Test void resumesIdempotentlyAndIsolatesTenants() throws Exception {
        String tenant="template-"+UUID.randomUUID();
        String id=UUID.randomUUID().toString();
        var config=Map.of("name","Billing helper","goal","Explain actual utility bills","step",0,"tools",java.util.List.of());
        String body=mapper.writeValueAsString(Map.of("id",id,"templateId","utilities","config",config));
        String path="/api/v1/tenants/"+tenant+"/template-setups";
        String first=mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.revision",is(0))).andReturn().getResponse().getContentAsString();
        String agent=mapper.readTree(first).path("agentId").asText();
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk()).andExpect(jsonPath("$.agentId",is(agent)));
        mvc.perform(get("/api/v1/tenants/"+tenant+"/agents")).andExpect(jsonPath("$",hasSize(1)));
        mvc.perform(get(path)).andExpect(jsonPath("$[0].config.goal",is("Explain actual utility bills")));
        mvc.perform(get("/api/v1/tenants/other-"+tenant+"/template-setups")).andExpect(jsonPath("$",hasSize(0)));
        String update=mapper.writeValueAsString(Map.of("revision",0,"config",Map.of("name","Billing helper","goal","Explain bill and next steps","step",1,"tools",java.util.List.of())));
        mvc.perform(put("/api/v1/tenants/other-"+tenant+"/template-setups/"+id).contentType(MediaType.APPLICATION_JSON).content(update)).andExpect(status().isNotFound());
        mvc.perform(put(path+"/"+id).contentType(MediaType.APPLICATION_JSON).content(update)).andExpect(status().isOk()).andExpect(jsonPath("$.revision",is(1)));
        mvc.perform(put(path+"/"+id).contentType(MediaType.APPLICATION_JSON).content(update)).andExpect(status().isConflict());
        mvc.perform(get("/api/v1/tenants/"+tenant+"/agents/"+agent+"/versions")).andExpect(jsonPath("$",hasSize(0)));
    }
    @Test void rejectsUnknownTemplatesAndInvalidForms() throws Exception {
        String path="/api/v1/tenants/template-invalid/template-setups";
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content("{}" )).andExpect(status().isBadRequest());
        String body=mapper.writeValueAsString(Map.of("id",UUID.randomUUID().toString(),"templateId","unknown","config",Map.of("name","Agent","goal","Goal","step",0)));
        mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
    }
}
