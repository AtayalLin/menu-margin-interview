package com.menumargin.auth;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * 取得登入者所屬店家。店家 ID 只來自已驗證簽章的 JWT，
 * 不採用 request body、query 或網址帶來的 storeId（避免改參數就看到別家資料）。
 */
public final class CurrentStore {

    static final String CLAIM = "storeId";

    private CurrentStore() {
    }

    public static Long of(Jwt jwt) {
        Object value = jwt.getClaim(CLAIM);
        return ((Number) value).longValue();
    }
}
