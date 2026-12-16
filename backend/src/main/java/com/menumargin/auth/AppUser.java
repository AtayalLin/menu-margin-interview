package com.menumargin.auth;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.menumargin.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

/** 系統使用者；密碼只存 BCrypt 雜湊，永遠不回傳給前端 */
@Getter @Setter @Entity
@Table(name = "app_user") // user 是部分資料庫的保留字，改用 app_user
public class AppUser extends BaseEntity {
    private Long storeId;
    private String username;

    @JsonIgnore
    private String passwordHash;

    private String displayName;
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
