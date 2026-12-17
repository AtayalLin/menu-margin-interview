package com.menumargin.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

/** 使用者確認後送出的明細：以這份為準，不採用解析器的原始輸出 */
public record ApplyQuoteRequest(
    @NotEmpty(message = "至少要確認一筆報價")
    @Size(max = 50, message = "一次最多 50 筆")
    List<@Valid @NotNull ConfirmedLine> lines) {

    public record ConfirmedLine(
        @NotNull(message = "請選擇食材")
        Long ingredientId,

        @NotNull(message = "請輸入進貨數量")
        @Positive(message = "進貨數量必須大於 0")
        @DecimalMax(value = "100000", message = "進貨數量不合理")
        @Digits(integer = 6, fraction = 3, message = "進貨數量最多小數 3 位")
        BigDecimal purchaseQty,

        @NotNull(message = "請輸入價格")
        @Positive(message = "價格必須大於 0")
        @DecimalMax(value = "1000000", message = "價格不合理")
        @Digits(integer = 7, fraction = 2, message = "價格最多小數 2 位")
        BigDecimal purchasePrice,

        /** 對應解析建議的第幾筆（只用來統計被修正的筆數，可省略） */
        Integer lineNo) {
    }
}
