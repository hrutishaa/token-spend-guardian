package dev.hrutishaa.tokenspend.notify;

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

@SpringBootTest(properties = "guardian.alerts.email-to=ops@example.com")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EmailOutboxApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void recordsAnEmailStubForAWasteAlert() throws Exception {
        mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "project": "invoice-bot",
                                  "provider": "openai",
                                  "model": "gpt-4o-mini",
                                  "promptTokens": 4500,
                                  "completionTokens": 10,
                                  "cachedPromptTokens": 4500,
                                  "systemPromptTokens": 4500,
                                  "occurredAt": "2026-11-04T12:00:00Z",
                                  "requestId": "mail-1"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alerts[0].rule").value("HUGE_SYSTEM_PROMPT"));

        mockMvc.perform(get("/api/v1/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].channel").value("EMAIL"))
                .andExpect(jsonPath("$[0].status").value("RECORDED"))
                .andExpect(jsonPath("$[0].destination").value("ops@example.com"))
                .andExpect(jsonPath("$[0].body").value(org.hamcrest.Matchers.containsString("HUGE_SYSTEM_PROMPT")));
    }
}
