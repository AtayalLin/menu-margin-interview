package com.menumargin.onboarding;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.nio.file.Path;

/**
 * 只有設定 APP_ONBOARD_DIR 時才會啟用：匯入該資料夾的 CSV，印出結果後結束程式（不啟動網站）。
 * 用法見 DEMO_GUIDE.md「新增一家店」。密碼由 ONBOARD_PASSWORD 提供，不會寫進日誌。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.onboard.dir")
class OnboardingRunner implements CommandLineRunner {

    private final StoreOnboardingService onboarding;
    private final ApplicationContext context;
    private final String dir;
    private final String password;

    OnboardingRunner(StoreOnboardingService onboarding, ApplicationContext context,
                     @Value("${app.onboard.dir}") String dir,
                     @Value("${app.onboard.password:}") String password) {
        this.onboarding = onboarding;
        this.context = context;
        this.dir = dir;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        int exitCode;
        try {
            var r = onboarding.importFrom(Path.of(dir), password);
            log.info("建檔完成：{}（帳號 {}），食材 {} 項、菜色 {} 道、配方 {} 列",
                r.storeName(), r.username(), r.ingredientCount(), r.dishCount(), r.recipeCount());
            exitCode = 0;
        } catch (StoreOnboardingService.OnboardingException e) {
            log.error("建檔失敗，沒有寫入任何資料：{}", e.getMessage());
            exitCode = 1;
        }
        int code = exitCode;
        System.exit(SpringApplication.exit(context, () -> code));
    }
}
