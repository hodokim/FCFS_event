package com.coinevent.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EventEntryRequest {
    private Long userId;
    private Integer couponId;
    private Integer coinAmount;
}