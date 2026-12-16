package com.menumargin.web.dto;

import java.time.Instant;

public record LoginResponse(String token, Instant expiresAt, String displayName, String storeName) {
}
