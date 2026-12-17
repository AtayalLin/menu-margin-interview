package com.menumargin;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Swagger 要能實際操作：不登入也看得到文件，而且有 Bearer 驗證設定，
 * 審閱者在 Swagger UI 按「Authorize」貼上 token 後，就能直接呼叫需要登入的 API。
 */
@SpringBootTest(properties = "app.ai.mode=mock")
@AutoConfigureMockMvc
class ApiDocsTest {

    @Autowired MockMvc mvc;

    @Test
    void apiDocsArePublicAndDeclareBearerAuth() throws Exception {
        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.info.title").value("MenuMargin API"))
            .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
            .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
            .andExpect(jsonPath("$.security[0].bearerAuth").isArray());
    }
}
