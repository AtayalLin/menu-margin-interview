package com.menumargin.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
    @NotBlank(message = "請輸入帳號") @Size(max = 50) String username,
    @NotBlank(message = "請輸入密碼") @Size(max = 100) String password) {
}
