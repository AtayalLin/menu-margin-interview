package com.menumargin.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** 給前端與 Docker 確認後端可連線；只回傳非機密資訊（不含金鑰或連線字串）。 */
@RestController
public class HealthController {

    private final String aiMode;

    HealthController(@Value("${app.ai.mode}") String aiMode) {
        this.aiMode = aiMode;
    }

    @GetMapping("/api/health")
    Map<String, String> health() {
        return Map.of("status", "UP", "aiMode", aiMode);
    }
}
