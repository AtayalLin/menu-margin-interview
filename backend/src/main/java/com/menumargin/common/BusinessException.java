package com.menumargin.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 業務規則錯誤：帶有 HTTP 狀態碼與錯誤代碼，由 ApiExceptionHandler 轉成 ProblemDetail。
 * 例：報價已套用 → 409 QUOTE_ALREADY_APPLIED；AI 無回應 → 502 AI_UNAVAILABLE
 */
@Getter
public class BusinessException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public BusinessException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    /** 找不到，或資料屬於別家店：兩種情況回應相同，不透露「這筆資料存在但不是你的」 */
    public static BusinessException notFound(String resource) {
        return new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "找不到" + resource);
    }
}
