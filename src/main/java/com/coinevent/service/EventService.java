package com.coinevent.service;

import com.coinevent.dto.*;
import com.coinevent.exception.BusinessException;
import com.coinevent.exception.ErrorCode;
import com.coinevent.mapper.EventMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class EventService {

    private final EventMapper eventMapper;
    private final RedisTemplate<String, String> redisTemplate;

    private static final int MAX_COINS_PER_USER = 3;
    private static final String RAFFLE_COIN_POOL_KEY = "raffle_coin_pool";
    private static final String USER_ACQUIRED_COUNT_KEY_PREFIX = "user_acquired_count:";

    @PostConstruct
    public void init() {
        Integer totalCoins = eventMapper.getTotalCoins();
        if (totalCoins != null) {
            redisTemplate.opsForValue().set(RAFFLE_COIN_POOL_KEY, String.valueOf(totalCoins));
            log.info("Redis 코인 수량 초기화 완료: {}개", totalCoins);
        }
    }

    public void acquireCoin(Long userId) {
        String userAcquiredKey = USER_ACQUIRED_COUNT_KEY_PREFIX + userId;

        // Redis에서 사용자의 누적 획득 횟수를 원자적으로 증가시킴
        Long totalAcquiredCount = redisTemplate.opsForValue().increment(userAcquiredKey);

        if (totalAcquiredCount == 1) {
            // 키의 만료시간을 설정하여 메모리 낭비를 방지(1일)
            redisTemplate.expire(userAcquiredKey, 1, TimeUnit.DAYS);

            Integer countFromDb = eventMapper.getUserTotalAcquiredCount(userId);
            if (countFromDb != null && countFromDb > 0) {
                // DB에 이미 기록이 있다면 Redis 값을 DB 값 기준으로 1 증가시켜 다시 설정
                totalAcquiredCount = (long) countFromDb + 1;
                redisTemplate.opsForValue().set(userAcquiredKey, String.valueOf(totalAcquiredCount));
            }
        }

        // 1. 누적 획득 횟수가 최대치를 초과했는지 확인
        if (totalAcquiredCount > MAX_COINS_PER_USER) {
            // 초과했다면, 방금 증가시킨 카운트를 다시 원복하고 예외 처리
            redisTemplate.opsForValue().decrement(userAcquiredKey);
            throw new BusinessException(ErrorCode.COIN_ACQUISITION_LIMIT_EXCEEDED);
        }

        // 2. 전체 코인 풀에서 코인을 차감
        Long remainingCoins = redisTemplate.opsForValue().decrement(RAFFLE_COIN_POOL_KEY);

        // 3. 전체 코인 풀이 소진되었다면 모든 작업을 원복
        if (remainingCoins != null && remainingCoins < 0) {
            redisTemplate.opsForValue().increment(RAFFLE_COIN_POOL_KEY); // 전체 코인 풀 원복
            redisTemplate.opsForValue().decrement(userAcquiredKey);      // 사용자 누적 획득 횟수 원복
            throw new BusinessException(ErrorCode.COIN_OUT_OF_STOCK);
        }

        // 4. 모든 검증을 통과했다면, DB에 최종 결과를 비동기적으로 저장
        updateCoinDataInDb(userId);
    }

    @Async
    @Transactional
    public void updateCoinDataInDb(Long userId) {
        try {
            eventMapper.createUserIfNotExists(userId);
            // 현재 보유 코인과 누적 획득 코인을 모두 1씩 증가시킴
            eventMapper.increaseUserCoins(userId, 1);
            eventMapper.increaseUserTotalAcquiredCount(userId, 1);
            eventMapper.decreaseTotalCoins(1);
        } catch (Exception e) {
            log.error("DB 코인 데이터 업데이트 중 오류 발생 - userId: {}", userId, e);
        }
    }

    @Transactional
    public void enterRaffle(EventEntryRequest request) {
        Integer userCoins = eventMapper.getUserCoins(request.getUserId());
        if (userCoins == null || userCoins < request.getCoinAmount()) {
            throw new BusinessException(ErrorCode.COIN_NOT_ENOUGH);
        }
        eventMapper.decreaseUserCoins(request.getUserId(), request.getCoinAmount());
        eventMapper.createRaffleEntry(request.getUserId(), request.getCouponId(), request.getCoinAmount());
    }

    @Transactional
    public void withdrawRaffleEntry(EventEntryRequest request) {
        Integer spentCoins = eventMapper.findSpentCoinsByEntry(request.getUserId(), request.getCouponId());
        if (spentCoins == null) {
            throw new BusinessException(ErrorCode.ENTRY_NOT_FOUND);
        }
        eventMapper.deleteRaffleEntry(request.getUserId(), request.getCouponId());
        eventMapper.increaseUserCoins(request.getUserId(), spentCoins);
    }

    @Transactional(readOnly = true)
    public List<UserEntryDto> getUserEntries(long userId) {
        return eventMapper.findEntriesByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<CouponStatusDto> getCouponEntryStatus() {
        return eventMapper.getCouponStatus();
    }

    @Transactional(readOnly = true)
    public Integer getUserCoinCount(long userId) {
        Integer userCoins = eventMapper.getUserCoins(userId);
        return (userCoins == null) ? 0 : userCoins;
    }

    @Transactional(readOnly = true)
    public EventStatusDto getOverallCoinStatus() {
        // 1. 남은 전체 코인 수를 조회합니다.
        Integer remainingCoins = eventMapper.getTotalCoins();
        if (remainingCoins == null) {
            remainingCoins = 0;
        }

        // 2. 모든 사용자의 누적 획득 현황을 조회
        List<UserAcquiredCoinDto> userStatusList = eventMapper.findAllUserAcquiredCounts();

        // 3. 두 데이터를 합쳐서 새로운 DTO로 반환
        return new EventStatusDto(remainingCoins, userStatusList);
    }
}