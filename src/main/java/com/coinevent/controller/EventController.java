package com.coinevent.controller;

import com.coinevent.dto.*;
import com.coinevent.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/event")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    /**
     * 선착순으로 응모 코인을 획득하는 API
     * @param userId 사용자 ID
     * @return 성공 메시지
     */
    @PostMapping("/acquire-coin")
    public ResponseEntity<ApiResponse<String>> acquireCoin(@RequestParam Long userId) {
        eventService.acquireCoin(userId);
        return ResponseEntity.ok(ApiResponse.success("코인이 성공적으로 획득되었습니다."));
    }

    /**
     * 휴가 쿠폰에 응모하는 API
     * @param request 사용자 ID, 쿠폰 ID, 응모할 코인 수
     * @return 성공 메시지
     */
    @PostMapping("/enter")
    public ResponseEntity<ApiResponse<String>> enterEvent(@RequestBody EventEntryRequest request) {
        eventService.enterRaffle(request);
        return ResponseEntity.ok(ApiResponse.success("응모가 성공적으로 완료되었습니다."));
    }

    /**
     * 응모를 철회하는 API
     * @param request 사용자 ID, 쿠폰 ID
     * @return 성공 메시지
     */
    @PostMapping("/withdraw")
    public ResponseEntity<ApiResponse<String>> withdrawEntry(@RequestBody EventEntryRequest request) {
        eventService.withdrawRaffleEntry(request);
        return ResponseEntity.ok(ApiResponse.success("응모가 성공적으로 철회되었습니다."));
    }

    /**
     * 특정 사용자의 응모 현황 조회
     */
    @GetMapping("/entries/user/{userId}")
    public ResponseEntity<ApiResponse<List<UserEntryDto>>> getUserEntries(@PathVariable long userId) {
        List<UserEntryDto> entries = eventService.getUserEntries(userId);
        return ResponseEntity.ok(ApiResponse.success(entries));
    }

    /**
     * 휴가 쿠폰별 전체 응모 현황 조회
     */
    @GetMapping("/entries/coupons")
    public ResponseEntity<ApiResponse<List<CouponStatusDto>>> getCouponStatus() {
        List<CouponStatusDto> statusList = eventService.getCouponEntryStatus();
        return ResponseEntity.ok(ApiResponse.success(statusList));
    }

    /**
     * 사용자 코인 수량 조회
     */
    @GetMapping("/coins/user/{userId}")
    public ResponseEntity<ApiResponse<Integer>> getUserCoinCount(@PathVariable long userId) {
        Integer coinCount = eventService.getUserCoinCount(userId);
        return ResponseEntity.ok(ApiResponse.success(coinCount));
    }

    /**
     * 전체 응모 코인 현황 및 사용자별 획득 현황 조회
     */
    @GetMapping("/coins/status")
    public ResponseEntity<ApiResponse<EventStatusDto>> getOverallCoinStatus() {
        EventStatusDto status = eventService.getOverallCoinStatus();
        return ResponseEntity.ok(ApiResponse.success(status));
    }
}