package com.coinevent.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CouponStatusDto {
    private String couponName;
    private long totalEntries; // 총 응모자 수
    private long totalCoinsSpent; // 응모된 코인 총합
}