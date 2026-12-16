package com.menumargin.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 長度上限同時限制送給 AI 的輸入量（成本與濫用風險） */
public record ParseQuoteRequest(
    @NotBlank(message = "請貼上供應商的報價內容")
    @Size(max = 2000, message = "報價內容最多 2000 字")
    String text) {
}
