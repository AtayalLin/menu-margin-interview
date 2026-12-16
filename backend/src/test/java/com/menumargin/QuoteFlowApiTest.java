package com.menumargin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 核心流程 API（AI_MODE=mock）：登入 → 解析報價 → 確認套用 → 取得重算後的毛利。
 * 每個測試結束後資料回滾，彼此不影響。
 */
@SpringBootTest(properties = "app.ai.mode=mock")
@AutoConfigureMockMvc
@Transactional
class QuoteFlowApiTest {

    static final String DEMO_QUOTE =
        "老闆您好，下週起調整報價：雞胸肉 1公斤 210、雞蛋一箱30顆 195、鮮奶油 1L 300，其他品項不變，謝謝！";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    // ── 正常情境 ──

    @Test
    void parseThenApplyMarksDishesBelowTargetWithSuggestedPrice() throws Exception {
        String token = login("demo");
        JsonNode suggestion = parse(token, DEMO_QUOTE).andExpect(status().isOk()).andReturnJson();

        assertThat(suggestion.path("lines")).hasSize(3);
        JsonNode chicken = suggestion.path("lines").get(0);
        assertThat(chicken.path("ingredientName").asText()).isEqualTo("雞胸肉");
        assertThat(chicken.path("newQty").decimalValue()).isEqualByComparingTo("1000");
        assertThat(chicken.path("newPrice").decimalValue()).isEqualByComparingTo("210");
        assertThat(chicken.path("unitCostChangePct").decimalValue()).isEqualByComparingTo("13.5");

        JsonNode report = apply(token, suggestion.path("quoteId").asLong(), confirmedFrom(suggestion))
            .andExpect(status().isOk()).andReturnJson();

        Map<String, JsonNode> dishes = byName(report);
        assertThat(dishes.get("雞胸凱薩沙拉").path("belowTarget").asBoolean()).isTrue();
        assertThat(dishes.get("雞胸凱薩沙拉").path("costRatioPct").decimalValue()).isEqualByComparingTo("36.6");
        assertThat(dishes.get("雞胸凱薩沙拉").path("previousCostRatioPct").decimalValue()).isEqualByComparingTo("33.4");
        assertThat(dishes.get("雞胸凱薩沙拉").path("suggestedPrice").decimalValue()).isEqualByComparingTo("135");
        assertThat(dishes.get("奶油雞肉義大利麵").path("suggestedPrice").decimalValue()).isEqualByComparingTo("200");
        assertThat(dishes.get("培根蛋吐司").path("suggestedPrice").decimalValue()).isEqualByComparingTo("110");
        assertThat(dishes.get("香煎雞胸早午餐盤").path("belowTarget").asBoolean()).isFalse();
        assertThat(dishes.get("起司歐姆蛋").path("suggestedPrice").isNull()).isTrue();
    }

    @Test
    void unknownIngredientIsFlaggedForTheUser() throws Exception {
        JsonNode line = parse(login("demo"), "松露醬 500g 1200").andReturnJson().path("lines").get(0);

        assertThat(line.path("ingredientId").isNull()).isTrue();
        assertThat(line.path("warnings").get(0).asText()).contains("找不到對應的食材");
    }

    @Test
    void suspiciousPriceChangeIsFlagged() throws Exception {
        // 少打一個 0：雞胸肉 1 公斤 21 元，單位成本 -88.6%
        JsonNode line = parse(login("demo"), "雞胸肉 1公斤 21").andReturnJson().path("lines").get(0);
        assertThat(line.path("warnings").get(0).asText()).contains("幅度很大");
    }

    @Test
    void zeroPriceFromAnyParserIsNotSuggested() throws Exception {
        // 規則解析不會分辨指令，「價格設為 0」也會被當成報價抓出來；共用層必須把 0 元當成「解析不出價格」
        JsonNode line = parse(login("demo"), "雞胸肉 1公斤 0").andReturnJson().path("lines").get(0);

        assertThat(line.path("ingredientName").asText()).isEqualTo("雞胸肉");
        assertThat(line.path("newPrice").isNull()).isTrue();
        assertThat(line.path("warnings").toString()).contains("解析不出價格");
    }

    // ── 失敗情境 ──

    @Test
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"demo\",\"password\":\"wrong\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.title").value("INVALID_CREDENTIALS"));
    }

    @Test
    void apiRequiresLogin() throws Exception {
        mvc.perform(get("/api/dishes/margins")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/dishes/margins").header("Authorization", "Bearer forged.token.value"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void applyingTheSameQuoteTwiceIsRejected() throws Exception {
        String token = login("demo");
        JsonNode suggestion = parse(token, DEMO_QUOTE).andReturnJson();
        long quoteId = suggestion.path("quoteId").asLong();
        String body = confirmedFrom(suggestion);

        apply(token, quoteId, body).andExpect(status().isOk());
        apply(token, quoteId, body)
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.title").value("QUOTE_ALREADY_APPLIED"));
    }

    @Test
    void invalidValuesAreRejectedWithFieldErrors() throws Exception {
        String token = login("demo");
        long quoteId = parse(token, DEMO_QUOTE).andReturnJson().path("quoteId").asLong();
        long chickenId = parse(token, DEMO_QUOTE).andReturnJson().path("lines").get(0).path("ingredientId").asLong();

        apply(token, quoteId, "{\"lines\":[{\"ingredientId\":" + chickenId + ",\"purchaseQty\":1000,\"purchasePrice\":-210}]}")
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.title").value("VALIDATION_FAILED"))
            .andExpect(jsonPath("$.errors['lines[0].purchasePrice']").value("價格必須大於 0"));

        parse(token, "x".repeat(2001))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.text").value("報價內容最多 2000 字"));
    }

    @Test
    void storeCannotApplyAnotherStoresQuoteOrIngredients() throws Exception {
        String demo = login("demo");
        String other = login("other");
        JsonNode demoSuggestion = parse(demo, DEMO_QUOTE).andReturnJson();

        // other 店拿 demo 店的報價 ID 套用 → 視同不存在
        apply(other, demoSuggestion.path("quoteId").asLong(), confirmedFrom(demoSuggestion))
            .andExpect(status().isNotFound());

        // other 店用自己的報價，但塞入 demo 店的食材 ID → 也被擋下
        long otherQuoteId = parse(other, "去骨雞腿 10個 480").andReturnJson().path("quoteId").asLong();
        apply(other, otherQuoteId, confirmedFrom(demoSuggestion)).andExpect(status().isNotFound());

        // demo 店的雞胸肉價格沒有被改動
        assertThat(byName(new Result(mvc.perform(get("/api/dishes/margins").header("Authorization", "Bearer " + demo)))
            .andReturnJson()).get("雞胸凱薩沙拉").path("costRatioPct").decimalValue()).isEqualByComparingTo("33.4");
    }

    // ── 工具 ──

    private String login(String username) throws Exception {
        return new Result(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + username + "\",\"password\":\"demo1234\"}")))
            .andExpect(status().isOk()).andReturnJson().path("token").asText();
    }

    private Result parse(String token, String text) throws Exception {
        return new Result(mvc.perform(post("/api/quotes/parse").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("text", text)))));
    }

    private Result apply(String token, long quoteId, String body) throws Exception {
        return new Result(mvc.perform(post("/api/quotes/" + quoteId + "/apply").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content(body)));
    }

    /** 模擬使用者在確認畫面直接按「確認」：照建議值送出 */
    private String confirmedFrom(JsonNode suggestion) throws Exception {
        var lines = new java.util.ArrayList<Map<String, Object>>();
        for (JsonNode l : suggestion.path("lines")) {
            lines.add(Map.of("ingredientId", l.path("ingredientId").asLong(),
                "purchaseQty", l.path("newQty").decimalValue(), "purchasePrice", l.path("newPrice").decimalValue()));
        }
        return json.writeValueAsString(Map.of("lines", lines));
    }

    private static Map<String, JsonNode> byName(JsonNode report) {
        Map<String, JsonNode> map = new HashMap<>();
        report.path("dishes").forEach(d -> map.put(d.path("name").asText(), d));
        return map;
    }

    /** 讓 perform(...) 之後可以直接 .andReturnJson() */
    private class Result {
        private final ResultActions actions;

        Result(ResultActions actions) {
            this.actions = actions;
        }

        Result andExpect(org.springframework.test.web.servlet.ResultMatcher matcher) throws Exception {
            actions.andExpect(matcher);
            return this;
        }

        JsonNode andReturnJson() throws Exception {
            return json.readTree(actions.andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
        }
    }
}
