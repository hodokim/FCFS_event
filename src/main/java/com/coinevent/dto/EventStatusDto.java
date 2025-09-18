package com.coinevent.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
public class EventStatusDto {
    private int remainingCoins; // 남은 전체 코인 수
    private List<UserAcquiredCoinDto> userAcquiredStatus; // 사용자별 누적 획득 현황 목록
}