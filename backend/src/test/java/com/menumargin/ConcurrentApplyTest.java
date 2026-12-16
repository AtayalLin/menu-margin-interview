package com.menumargin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * 同一張報價「同時」送出兩次（例如連點兩下、兩個分頁一起按）：只能套用一次。
 * 這裡要讓交易真的提交，所以不加 @Transactional，並使用獨立的 H2 資料庫，不影響其他測試。
 */
@SpringBootTest(properties = {
    "app.ai.mode=mock",
    "spring.datasource.url=jdbc:h2:mem:concurrency;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class ConcurrentApplyTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void sameQuoteSubmittedTwiceAtOnceIsAppliedOnlyOnce() throws Exception {
        String token = body(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"username\":\"demo\",\"password\":\"demo1234\"}"))).path("token").asText();
        JsonNode suggestion = body(mvc.perform(post("/api/quotes/parse").header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON).content("{\"text\":\"雞胸肉 1公斤 210\"}")));
        JsonNode line = suggestion.path("lines").get(0);
        String apply = json.writeValueAsString(Map.of("lines", List.of(Map.of(
            "ingredientId", line.path("ingredientId").asLong(), "purchaseQty", 1000, "purchasePrice", 210))));
        String url = "/api/quotes/" + suggestion.path("quoteId").asLong() + "/apply";

        // 兩個執行緒在同一時間點送出
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return mvc.perform(post(url).header("Authorization", "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON).content(apply)).andReturn().getResponse().getStatus();
            }));
        }
        start.countDown();
        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> r : results) statuses.add(r.get(30, TimeUnit.SECONDS));
        pool.shutdown();

        assertThat(statuses).containsExactlyInAnyOrder(200, 409);

        // 價格確實更新為 210（只套用一次，沒有因為失敗的那一次而回滾或重複）
        JsonNode ingredients = body(mvc.perform(get("/api/ingredients").header("Authorization", "Bearer " + token)));
        ingredients.forEach(i -> {
            if (i.path("name").asText().equals("雞胸肉")) {
                assertThat(i.path("purchasePrice").decimalValue()).isEqualByComparingTo("210");
            }
        });
    }

    private JsonNode body(org.springframework.test.web.servlet.ResultActions actions) throws Exception {
        return json.readTree(actions.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
    }
}
