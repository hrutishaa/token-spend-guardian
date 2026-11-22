package dev.hrutishaa.tokenspend.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = "guardian.security.ingest-api-key=test-key")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiKeyFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void requiresTheIngestKeyAndLeavesActuatorOpen() throws Exception {
        String body = """
                {
                  "project": "invoice-bot",
                  "provider": "openai",
                  "model": "gpt-4o-mini",
                  "promptTokens": 10,
                  "completionTokens": 1,
                  "occurredAt": "2026-11-04T12:00:00Z"
                }
                """;
        mockMvc.perform(post("/api/v1/usage").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("unauthorized"));
        mockMvc.perform(get("/api/v1/usage"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/usage")
                        .header(ApiKeyFilter.HEADER, "test-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }
}
