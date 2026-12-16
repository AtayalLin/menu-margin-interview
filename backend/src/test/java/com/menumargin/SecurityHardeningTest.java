package com.menumargin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 簡報第 7 頁「後端可思考」中，核心流程測試沒涵蓋到的三項：
 * SQL Injection、錯誤回應（未預期錯誤）、日誌內容。
 */
@SpringBootTest(properties = "app.ai.mode=mock")
@AutoConfigureMockMvc
@Transactional
@ExtendWith(OutputCaptureExtension.class)
@Import(SecurityHardeningTest.BoomConfig.class)
class SecurityHardeningTest {

    static final String INTERNAL_SECRET = "jdbc:mysql://db:3306/menumargin password=s3cr3t";

    /** 只在這個測試存在的端點：模擬程式內部丟出帶有敏感資訊的例外 */
    @TestConfiguration   // 不會被元件掃描撿到，只有 @Import 的這個測試看得到
    @RestController
    static class BoomConfig {
        @GetMapping("/api/test-only/boom")
        String boom() {
            throw new IllegalStateException(INTERNAL_SECRET);
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void sqlInjectionPayloadsAreTreatedAsPlainData() throws Exception {
        // 登入：經典的 ' OR '1'='1 不會讓查詢變成「永遠成立」
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", "demo' OR '1'='1", "password", "' OR '1'='1"))))
            .andExpect(status().isUnauthorized());

        // 報價文字：DROP TABLE 只會被當成文字存起來
        String token = login();
        mvc.perform(post("/api/quotes/parse").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("text", "雞蛋'; DROP TABLE ingredient; -- 一箱30顆 195"))))
            .andExpect(status().isOk());

        JsonNode ingredients = body(mvc.perform(get("/api/ingredients").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andReturn());
        assertThat(ingredients).hasSize(8);
    }

    @Test
    void unexpectedErrorsRevealNoInternals(CapturedOutput output) throws Exception {
        MvcResult result = mvc.perform(get("/api/test-only/boom").header("Authorization", "Bearer " + login()))
            .andExpect(status().isInternalServerError()).andReturn();
        String response = result.getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(response).contains("系統發生錯誤，請稍後再試")
            .doesNotContain("s3cr3t", "jdbc:", "IllegalStateException", "at com.menumargin", "trace");
        // 細節只留在伺服器日誌，方便排查
        assertThat(output.getOut()).contains("IllegalStateException");
    }

    @Test
    void logsNeverContainPasswordsTokensOrQuoteText(CapturedOutput output) throws Exception {
        String quoteText = "鮮奶油 1L 300 供應商私訊內容-獨特標記";
        String token = login();
        mvc.perform(post("/api/quotes/parse").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("text", quoteText))))
            .andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("username", "demo", "password", "wrong-pass-xyz"))))
            .andExpect(status().isUnauthorized());

        assertThat(output.getAll()).contains("解析完成")   // 確認確實有攔截到日誌
            .doesNotContain("demo1234", "wrong-pass-xyz", token, "獨特標記");
    }

    private String login() throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"demo\",\"password\":\"demo1234\"}"))
            .andExpect(status().isOk()).andReturn();
        return body(result).path("token").asText();
    }

    private JsonNode body(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
