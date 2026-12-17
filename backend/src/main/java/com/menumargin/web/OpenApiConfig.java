package com.menumargin.web;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger 文件設定：宣告 Bearer JWT，讓 Swagger UI 出現「Authorize」按鈕。
 * 先呼叫 POST /api/auth/login 取得 token，按 Authorize 貼上後即可呼叫其他 API。
 * （瀏覽器版本不經過這裡：前端由 BFF 把 token 放在 httpOnly cookie。）
 */
@Configuration
@OpenAPIDefinition(
    info = @Info(title = "MenuMargin API", version = "1.0",
        description = "菜單毛利守門員：登入 → 解析報價 → 確認套用 → 查看毛利。示範帳號 demo／demo1234。"),
    security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
