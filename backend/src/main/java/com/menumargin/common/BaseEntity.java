package com.menumargin.common;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;

/**
 * 共用主鍵：資料庫自動編號。
 * 用連續數字（而不是隨機字串）是刻意的：越權測試時把網址的 id 換成別家店的，
 * 必須由後端依登入者的店家擋下，不能靠 id 難以猜測來保護。
 */
@Getter
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
}
