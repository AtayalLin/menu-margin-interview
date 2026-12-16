package com.menumargin.auth;

import com.menumargin.repository.StoreRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 建立兩個示範帳號，對應 V2__demo_data.sql 的兩家店。
 * 帳號放在這裡而不是 SQL，是為了讓密碼由 DEMO_PASSWORD 設定、並在啟動時才做 BCrypt 雜湊，
 * 不把密碼或雜湊寫死在程式碼與 migration 裡。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
class DemoUserSeeder implements CommandLineRunner {

    private final AppUserRepository users;
    private final StoreRepository stores;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    DemoUserSeeder(AppUserRepository users, StoreRepository stores, PasswordEncoder passwordEncoder,
                   @Value("${app.demo-password:demo1234}") String demoPassword) {
        this.users = users;
        this.stores = stores;
        this.passwordEncoder = passwordEncoder;
        // .env 裡留空（DEMO_PASSWORD=）時 Spring 會讀到空字串而不是預設值，這裡補回預設密碼
        this.demoPassword = demoPassword == null || demoPassword.isBlank() ? "demo1234" : demoPassword;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;
        create("demo", "晨光早午餐 老闆", "brunch");
        create("other", "巷口便當 老闆", "bento");
        log.info("已建立示範帳號：demo（晨光早午餐）／other（巷口便當）");
    }

    private void create(String username, String displayName, String storeCode) {
        AppUser u = new AppUser();
        u.setUsername(username);
        u.setDisplayName(displayName);
        u.setStoreId(stores.findByCode(storeCode).orElseThrow().getId());
        u.setPasswordHash(passwordEncoder.encode(demoPassword));
        users.save(u);
    }
}
