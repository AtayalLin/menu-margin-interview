package com.menumargin.onboarding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.menumargin.auth.AppUserRepository;
import com.menumargin.repository.StoreRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 代客建檔：匯入 CSV 後，新店家的老闆可以登入並看到自己的毛利；
 * CSV 有錯時指出檔案與行號，而且整批不寫入。用獨立的資料庫，避免影響其他測試。
 */
@SpringBootTest(properties = {"app.ai.mode=mock", "spring.datasource.url=jdbc:h2:mem:onboarding;MODE=MySQL;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class StoreOnboardingTest {

    static final String PASSWORD = "trial-pass-1";

    @Autowired StoreOnboardingService onboarding;
    @Autowired StoreRepository stores;
    @Autowired AppUserRepository users;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void importedStoreOwnerCanLogInAndSeeMargins(@TempDir Path dir) throws Exception {
        writeShop(dir, "noodle", "noodle-owner", "招牌湯麵,滷蛋,1");

        var result = onboarding.importFrom(dir, PASSWORD);
        assertThat(result.ingredientCount()).isEqualTo(3);
        assertThat(result.dishCount()).isEqualTo(2);

        String token = json.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"noodle-owner\",\"password\":\"" + PASSWORD + "\"}"))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8)).path("token").asText();

        JsonNode report = json.readTree(mvc.perform(get("/api/dishes/margins").header("Authorization", "Bearer " + token))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(report.path("storeName").asText()).isEqualTo("範例麵店");
        assertThat(report.path("dishes")).hasSize(2);
        // 招牌湯麵：麵條 200g（60 元/kg → 12）＋ 高湯 400ml（50 元/L → 20）＋ 滷蛋 1 顆（80 元/10 顆 → 8）＝ 40 ÷ 120
        JsonNode noodle = report.path("dishes").get(0);
        assertThat(noodle.path("name").asText()).isEqualTo("招牌湯麵");
        assertThat(noodle.path("cost").decimalValue()).isEqualByComparingTo("40");
        assertThat(noodle.path("costRatioPct").decimalValue()).isEqualByComparingTo("33.3");
    }

    @Test
    void invalidRowIsReportedWithFileAndLineAndNothingIsSaved(@TempDir Path dir) throws Exception {
        writeShop(dir, "broken", "broken-owner", "招牌湯麵,牛肉,100");

        assertThatThrownBy(() -> onboarding.importFrom(dir, PASSWORD))
            .isInstanceOf(StoreOnboardingService.OnboardingException.class)
            .hasMessageContaining("recipes.csv 第 4 行")
            .hasMessageContaining("沒有食材「牛肉」");
        assertThat(stores.findByCode("broken")).isEmpty();
        assertThat(users.findByUsername("broken-owner")).isEmpty();
    }

    @Test
    void shortPasswordIsRejected(@TempDir Path dir) throws Exception {
        writeShop(dir, "short", "short-owner", "招牌湯麵,滷蛋,1");
        assertThatThrownBy(() -> onboarding.importFrom(dir, "1234"))
            .hasMessageContaining("密碼至少要 8 個字元");
        assertThat(stores.findByCode("short")).isEmpty();
    }

    /** 一家虛構的麵店；lastRecipeLine 用來放正確或錯誤的最後一列 */
    private static void writeShop(Path dir, String code, String username, String lastRecipeLine) throws Exception {
        write(dir, "store.csv", "code,name,target_margin_pct,username,display_name",
            code + ",範例麵店,65," + username + ",範例麵店 老闆");
        write(dir, "ingredients.csv", "name,unit,purchase_qty,purchase_price",
            "麵條,G,1000,60", "豬骨高湯,ML,1000,50", "滷蛋,PCS,10,80");
        write(dir, "dishes.csv", "name,price", "招牌湯麵,120", "滷蛋小菜,30");
        write(dir, "recipes.csv", "dish,ingredient,quantity",
            "招牌湯麵,麵條,200", "招牌湯麵,豬骨高湯,400", lastRecipeLine, "滷蛋小菜,滷蛋,1");
    }

    private static void write(Path dir, String file, String... lines) throws Exception {
        Files.writeString(dir.resolve(file), String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
    }
}
