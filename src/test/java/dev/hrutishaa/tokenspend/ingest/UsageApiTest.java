package dev.hrutishaa.tokenspend.ingest;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UsageApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void ingestsAPricedCallAndReadsItBack() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event("invoice-bot", "gpt-4o-mini", 1000, 500, 400, 100, "abc", "1",
                                "2026-11-04T12:00:00Z", "req-priced", null)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.replay").value(false))
                .andExpect(jsonPath("$.pricedWithDefault").value(false))
                .andExpect(jsonPath("$.estimatedCostUsd").value(closeTo(0.00042, 0.00000001)))
                .andExpect(jsonPath("$.promptSimhash").value("0000000000000001"))
                .andExpect(jsonPath("$.alerts").isEmpty())
                .andReturn();

        String location = created.getResponse().getHeader("Location");
        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.project").value("invoice-bot"))
                .andExpect(jsonPath("$.requestId").value("req-priced"));

        mockMvc.perform(get("/api/v1/usage").param("project", "invoice-bot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].model").value("gpt-4o-mini"));
    }

    @Test
    void replayWithTheSameRequestIdDoesNotDuplicateAlerts() throws Exception {
        String body = event("invoice-bot", "gpt-4o-mini", 4000, 10, 0, 3000, "dup", "0",
                "2026-11-04T08:00:00Z", "req-replay", null);
        MvcResult first = mockMvc.perform(post("/api/v1/usage").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alerts[0].rule").value("HUGE_SYSTEM_PROMPT"))
                .andReturn();
        String id = com.jayway.jsonpath.JsonPath.read(first.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/v1/usage").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.replay").value(true))
                .andExpect(jsonPath("$.id").value(id));

        mockMvc.perform(get("/api/v1/alerts").param("rule", "HUGE_SYSTEM_PROMPT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void flagsHugePromptsLowCacheReuseAndNearDuplicates() throws Exception {
        mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event("side-bot", "gpt-4o-mini", 100, 20, 0, 10, "one", "0",
                                "2026-11-04T09:00:00Z", "near-1", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alerts").isEmpty());

        mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event("side-bot", "gpt-4o-mini", 100, 20, 0, 10, "two", "1",
                                "2026-11-04T09:05:00Z", "near-2", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alerts[0].rule").value("NEAR_DUPLICATE"))
                .andExpect(jsonPath("$.estimatedCostUsd").value(closeTo(0.000027, 0.00000001)));

        mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event("side-bot", "gpt-4o", 5000, 100, 0, 4500, "huge", null,
                                "2026-11-04T10:00:00Z", "huge-1", "ignore this prompt body")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricedWithDefault").value(false))
                .andExpect(content().string(containsString("HUGE_SYSTEM_PROMPT")))
                .andExpect(content().string(containsString("LOW_CACHE_REUSE")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("ignore this prompt body"))));
    }

    @Test
    void acknowledgesAnAlert() throws Exception {
        MvcResult created = mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event("invoice-bot", "gpt-4o-mini", 4500, 10, 4500, 4500, null, null,
                                "2026-11-04T11:00:00Z", "ack-1", null)))
                .andExpect(status().isCreated())
                .andReturn();
        String alertId = com.jayway.jsonpath.JsonPath.read(created.getResponse().getContentAsString(), "$.alerts[0].id");

        mockMvc.perform(post("/api/v1/alerts/" + alertId + "/acknowledge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));
        mockMvc.perform(post("/api/v1/alerts/" + alertId + "/acknowledge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACKNOWLEDGED"));
        mockMvc.perform(get("/api/v1/alerts").param("status", "OPEN").param("project", "invoice-bot"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void buildsDailyAndWeeklyDigests() throws Exception {
        mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event("invoice-bot", "gpt-4o-mini", 100, 20, 0, 10, "a", "0",
                                "2026-11-04T12:00:00Z", "day-1", null)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event("invoice-bot", "gpt-4o-mini", 5000, 100, 0, 4500, "b", "ff",
                                "2026-11-04T13:00:00Z", "day-2", null)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event("other", "gpt-4o-mini", 50, 10, 0, 0, "c", "0",
                                "2026-11-01T13:00:00Z", "prev-week", null)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/digests/daily").param("date", "2026-11-04"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.period").value("DAILY"))
                .andExpect(jsonPath("$.callCount").value(2))
                .andExpect(jsonPath("$.estimatedCostUsd").value(closeTo(0.000837, 0.00000002)))
                .andExpect(jsonPath("$.estimatedWasteUsd").value(closeTo(0.0005625, 0.00000002)))
                .andExpect(jsonPath("$.alertCount").value(2))
                .andExpect(jsonPath("$.byModel[0].key").value("gpt-4o-mini"))
                .andExpect(jsonPath("$.id").doesNotExist());

        mockMvc.perform(post("/api/v1/digests/daily").param("date", "2026-11-04"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNotEmpty());
        mockMvc.perform(post("/api/v1/digests/daily").param("date", "2026-11-04"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/digests").param("period", "DAILY"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));

        mockMvc.perform(get("/api/v1/digests/weekly").param("weekOf", "2026-11-05"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.periodStart").value("2026-11-02"))
                .andExpect(jsonPath("$.callCount").value(2));
    }

    @Test
    void rejectsInvalidUsageAndUnknownRoutes() throws Exception {
        mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event("invoice-bot", "gpt-4o-mini", 10, 1, 11, 0, null, null,
                                "2026-11-04T12:00:00Z", null, null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"));

        mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"project\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_failed"));

        mockMvc.perform(get("/api/v1/usage").param("from", "2026-11-05T00:00:00Z").param("to", "2026-11-04T00:00:00Z"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/alerts/not-a-uuid/acknowledge"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("bad_request"));

        mockMvc.perform(post("/api/v1/alerts/00000000-0000-0000-0000-000000000000/acknowledge"))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("not_found"));
    }

    @Test
    void exposesHealthInfoAndPrometheus() throws Exception {
        mockMvc.perform(post("/api/v1/usage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(event("invoice-bot", "unknown-model", 10, 1, 0, 0, null, null,
                                "2026-11-04T12:00:00Z", "metrics-1", null)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pricedWithDefault").value(true));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.service").value("token-spend-guardian"));
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.version").value("0.1.0"));
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("guardian_usage_events_total")))
                .andExpect(content().string(containsString("guardian_usage_cost_usd_total")));
        mockMvc.perform(get("/openapi.yaml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/v1/usage")));
    }

    private static String event(
            String project,
            String model,
            int prompt,
            int completion,
            int cached,
            int system,
            String hash,
            String simhash,
            String occurredAt,
            String requestId,
            String ignoredPrompt) {
        return """
                {
                  "project": "%s",
                  "provider": "openai",
                  "model": "%s",
                  "promptTokens": %d,
                  "completionTokens": %d,
                  "cachedPromptTokens": %d,
                  "systemPromptTokens": %d,
                  "promptHash": %s,
                  "promptSimhash": %s,
                  "occurredAt": "%s",
                  "requestId": %s,
                  "prompt": %s
                }
                """.formatted(
                project,
                model,
                prompt,
                completion,
                cached,
                system,
                json(hash),
                json(simhash),
                occurredAt,
                json(requestId),
                json(ignoredPrompt));
    }

    private static String json(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}
