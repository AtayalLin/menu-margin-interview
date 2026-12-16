package com.menumargin.auth;

import com.menumargin.common.BusinessException;
import com.menumargin.repository.StoreRepository;
import com.menumargin.web.dto.LoginRequest;
import com.menumargin.web.dto.LoginResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;

/** 登入：帳密正確就簽發 JWT，token 內帶 storeId，之後所有查詢都以它決定能看哪家店的資料 */
@RestController
class AuthController {

    private final AppUserRepository users;
    private final StoreRepository stores;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final Duration ttl;

    AuthController(AppUserRepository users, StoreRepository stores, PasswordEncoder passwordEncoder,
                   JwtEncoder jwtEncoder, @Value("${app.jwt.ttl-minutes}") long ttlMinutes) {
        this.users = users;
        this.stores = stores;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.ttl = Duration.ofMinutes(ttlMinutes);
    }

    @PostMapping("/api/auth/login")
    LoginResponse login(@Valid @RequestBody LoginRequest req) {
        AppUser user = users.findByUsername(req.username())
            .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
            // 帳號不存在與密碼錯誤回同一個訊息，不透露哪些帳號存在
            .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "帳號或密碼錯誤"));

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer("menu-margin")
            .subject(user.getUsername())
            .issuedAt(now)
            .expiresAt(now.plus(ttl))
            .claim(CurrentStore.CLAIM, user.getStoreId())
            .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
            JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();

        String storeName = stores.findById(user.getStoreId()).orElseThrow().getName();
        return new LoginResponse(token, now.plus(ttl), user.getDisplayName(), storeName);
    }
}
