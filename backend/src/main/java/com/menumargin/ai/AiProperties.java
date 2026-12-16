package com.menumargin.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** app.ai.*：金鑰只在伺服器端讀取，不會出現在任何回應、日誌或提示詞中 */
@ConfigurationProperties("app.ai")
public record AiProperties(String mode, String baseUrl, String apiKey, String model, int timeoutSeconds) {
}
