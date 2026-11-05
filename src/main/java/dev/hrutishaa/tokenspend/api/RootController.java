package dev.hrutishaa.tokenspend.api;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RootController {

    @GetMapping("/")
    public Map<String, String> root() {
        return Map.of(
                "service", "token-spend-guardian",
                "health", "/actuator/health",
                "metrics", "/actuator/prometheus",
                "openapi", "/openapi.yaml",
                "ingest", "POST /api/v1/usage");
    }
}
