package com.menumargin.domain;

import com.menumargin.common.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * 報價單：使用者貼上的供應商訊息。
 * 解析結果先回給前端讓使用者逐筆確認，確認後才變成 APPLIED 並更新食材價格；
 * 已套用的報價不能再套用一次（重複操作會收到 409）。
 */
@Getter @Setter @Entity
public class Quote extends BaseEntity {

    public enum Status { PENDING, APPLIED, DISCARDED }

    private Long storeId;
    private String rawText;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    private Status status = Status.PENDING;

    /** 樂觀鎖：同一張報價同時送出兩次（例如連點兩下），只有一次會成功 */
    @Version
    private Long version;

    private Instant createdAt;
    private Instant appliedAt;

    // ── Q5 驗證指標（見 V3__quote_metrics.sql）──
    /** 解析當下的建議（JSON），套用時用來判斷使用者改了哪幾筆 */
    @Column(length = 8000)
    private String suggestedLines;
    private Integer parsedCount;
    private Integer appliedCount;
    private Integer correctedCount;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Instant.now();
    }
}
