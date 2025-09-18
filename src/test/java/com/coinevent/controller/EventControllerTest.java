package com.coinevent.controller;

import com.coinevent.dto.*;
import com.coinevent.exception.BusinessException;
import com.coinevent.exception.ErrorCode;
import com.coinevent.service.EventService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventController.class)
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private EventService eventService;

    // === 1. 코인 획득 API 테스트 ===

    @Test
    @DisplayName("[성공] 코인 획득 API 호출 성공")
    void acquireCoin_Success() throws Exception {
        // given
        doNothing().when(eventService).acquireCoin(anyLong());

        // when
        ResultActions actions = mockMvc.perform(post("/api/event/acquire-coin")
                .param("userId", "1"));

        // then
        actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data", is("코인이 성공적으로 획득되었습니다.")));
    }

    @Test
    @DisplayName("[실패] 잔여 코인이 없어 획득 실패 시, COIN_OUT_OF_STOCK 오류 응답")
    void acquireCoin_Fail_OutOfStock() throws Exception {
        // given
        doThrow(new BusinessException(ErrorCode.COIN_OUT_OF_STOCK))
                .when(eventService).acquireCoin(anyLong());

        // when
        ResultActions actions = mockMvc.perform(post("/api/event/acquire-coin")
                .param("userId", "1"));

        // then
        actions.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is(ErrorCode.COIN_OUT_OF_STOCK.getCode())))
                .andExpect(jsonPath("$.message", is(ErrorCode.COIN_OUT_OF_STOCK.getMessage())));
    }

    @Test
    @DisplayName("[실패] 사용자 최대 보유 개수 초과 시, COIN_ACQUISITION_LIMIT_EXCEEDED 오류 응답")
    void acquireCoin_Fail_MaxCoinLimit() throws Exception {
        // given
        doThrow(new BusinessException(ErrorCode.COIN_ACQUISITION_LIMIT_EXCEEDED))
                .when(eventService).acquireCoin(anyLong());

        // when
        ResultActions actions = mockMvc.perform(post("/api/event/acquire-coin")
                .param("userId", "1"));

        // then
        actions.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is(ErrorCode.COIN_ACQUISITION_LIMIT_EXCEEDED.getCode())))
                .andExpect(jsonPath("$.message", is(ErrorCode.COIN_ACQUISITION_LIMIT_EXCEEDED.getMessage())));
    }

    // === 2. 이벤트 응모 API 테스트  ===

    @Test
    @DisplayName("[성공] 코인을 사용하여 이벤트에 성공적으로 응모")
    void enterEvent_Success() throws Exception {
        // given
        EventEntryRequest request = new EventEntryRequest();
        request.setUserId(1L);
        request.setCouponId(1);
        request.setCoinAmount(10);
        doNothing().when(eventService).enterRaffle(any(EventEntryRequest.class));

        // when
        ResultActions actions = mockMvc.perform(post("/api/event/enter")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // then
        actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.data", is("응모가 성공적으로 완료되었습니다.")));
    }

    @Test
    @DisplayName("[실패] 보유 코인이 부족하여 응모 실패")
    void enterEvent_Fail_CoinNotEnough() throws Exception {
        // given
        EventEntryRequest request = new EventEntryRequest();
        request.setUserId(1L);
        request.setCouponId(1);
        request.setCoinAmount(100); // 보유량보다 많이 응모
        doThrow(new BusinessException(ErrorCode.COIN_NOT_ENOUGH))
                .when(eventService).enterRaffle(any(EventEntryRequest.class));

        // when
        ResultActions actions = mockMvc.perform(post("/api/event/enter")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // then
        actions.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code", is(ErrorCode.COIN_NOT_ENOUGH.getCode())));
    }


    // === 3. 응모 철회 API 테스트 ===

    @Test
    @DisplayName("[성공] 응모를 성공적으로 철회")
    void withdrawEntry_Success() throws Exception {
        // given
        EventEntryRequest request = new EventEntryRequest();
        request.setUserId(1L);
        request.setCouponId(1);
        doNothing().when(eventService).withdrawRaffleEntry(any(EventEntryRequest.class));

        // when
        ResultActions actions = mockMvc.perform(post("/api/event/withdraw")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // then
        actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.data", is("응모가 성공적으로 철회되었습니다.")));
    }

    @Test
    @DisplayName("[실패] 존재하지 않는 응모 내역 철회 시도")
    void withdrawEntry_Fail_NotFound() throws Exception {
        // given
        EventEntryRequest request = new EventEntryRequest();
        request.setUserId(1L);
        request.setCouponId(99); // 없는 응모
        doThrow(new BusinessException(ErrorCode.ENTRY_NOT_FOUND))
                .when(eventService).withdrawRaffleEntry(any(EventEntryRequest.class));

        // when
        ResultActions actions = mockMvc.perform(post("/api/event/withdraw")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // then
        actions.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code", is(ErrorCode.ENTRY_NOT_FOUND.getCode())));
    }


    // === 4. 사용자 응모 현황 조회 API 테스트 ===

    @Test
    @DisplayName("[조회 성공] 특정 사용자의 응모 현황 조회")
    void getUserEntries_Success() throws Exception {
        // given
        long userId = 1L;
        UserEntryDto entry1 = new UserEntryDto();
        entry1.setCouponName("1일권 휴가 쿠폰");
        entry1.setCoinAmount(10);
        given(eventService.getUserEntries(userId)).willReturn(List.of(entry1));

        // when
        ResultActions actions = mockMvc.perform(get("/api/event/entries/user/{userId}", userId));

        // then
        actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].couponName", is("1일권 휴가 쿠폰")));
    }

    @Test
    @DisplayName("[조회 성공] 응모 내역이 없는 사용자의 현황 조회 시 빈 배열 반환")
    void getUserEntries_Success_NoData() throws Exception {
        // given
        long userId = 2L;
        given(eventService.getUserEntries(userId)).willReturn(Collections.emptyList());

        // when
        ResultActions actions = mockMvc.perform(get("/api/event/entries/user/{userId}", userId));

        // then
        actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));
    }


    // === 5. 쿠폰별 응모 현황 조회 API 테스트 ===

    @Test
    @DisplayName("[조회 성공] 쿠폰별 전체 응모 현황 조회")
    void getCouponStatus_Success() throws Exception {
        // given
        CouponStatusDto status1 = new CouponStatusDto();
        status1.setCouponName("1일권 휴가 쿠폰");
        status1.setTotalEntries(100);
        status1.setTotalCoinsSpent(1000);
        given(eventService.getCouponEntryStatus()).willReturn(List.of(status1));

        // when
        ResultActions actions = mockMvc.perform(get("/api/event/entries/coupons"));

        // then
        actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].totalEntries", is(100)))
                .andExpect(jsonPath("$.data[0].totalCoinsSpent", is(1000)));
    }

    // === 6. 사용자 코인 수량 조회 API 테스트 ===

    @Test
    @DisplayName("[조회 성공] 특정 사용자의 코인 수량 조회")
    void getUserCoinCount_Success() throws Exception {
        // given
        long userId = 1L;
        given(eventService.getUserCoinCount(userId)).willReturn(50);

        // when
        ResultActions actions = mockMvc.perform(get("/api/event/coins/user/{userId}", userId));

        // then
        actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.data", is(50)));
    }

    // === 7. 전체 코인 현황 조회 API 테스트 ===
    @Test
    @DisplayName("[조회 성공] 전체 응모 코인 현황과 사용자별 획득 목록을 함께 조회")
    void getOverallCoinStatus_Success() throws Exception {
        // given
        // 테스트용 가짜 데이터 생성
        UserAcquiredCoinDto user1 = new UserAcquiredCoinDto();
        user1.setUserId(1L);
        user1.setTotalAcquiredCount(3);

        List<UserAcquiredCoinDto> userList = List.of(user1);
        EventStatusDto mockStatus = new EventStatusDto(5000, userList);

        given(eventService.getOverallCoinStatus()).willReturn(mockStatus);

        // when
        ResultActions actions = mockMvc.perform(get("/api/event/coins/status"));

        // then
        actions.andExpect(status().isOk())
                .andExpect(jsonPath("$.data.remainingCoins", is(5000)))
                .andExpect(jsonPath("$.data.userAcquiredStatus", hasSize(1)))
                .andExpect(jsonPath("$.data.userAcquiredStatus[0].userId", is(1)))
                .andExpect(jsonPath("$.data.userAcquiredStatus[0].totalAcquiredCount", is(3)));
    }
}

