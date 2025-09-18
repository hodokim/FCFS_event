package com.coinevent.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserAcquiredCoinDto {
    private Long userId;
    private int totalAcquiredCount; // 해당 유저가 누적 획득한 코인 총량
}