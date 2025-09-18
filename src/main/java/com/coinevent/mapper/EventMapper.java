package com.coinevent.mapper;

import com.coinevent.dto.CouponStatusDto;
import com.coinevent.dto.UserAcquiredCoinDto;
import com.coinevent.dto.UserEntryDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper // MyBatis가 이 인터페이스를 Mapper로 인식하도록 함
public interface EventMapper {

    // 비관적 잠금을 사용하여 전체 코인 수량 조회
    Integer getTotalCoinsWithLock();

    // 전체 코인 수량 감소
    int decreaseTotalCoins(@Param("amount") int amount);

    // 사용자 정보가 없으면 생성
    void createUserIfNotExists(@Param("userId") long userId);

    // 사용자 보유 코인 조회
    Integer getUserCoins(@Param("userId") long userId);

    // 사용자 코인 증가
    int increaseUserCoins(@Param("userId") long userId, @Param("amount") int amount);

    // 사용자 코인 감소
    int decreaseUserCoins(@Param("userId") long userId, @Param("amount") int amount);

    // 응모 내역 생성 또는 업데이트
    int createRaffleEntry(@Param("userId") long userId, @Param("couponId") int couponId, @Param("amount") int amount);

    // 응모 시 사용한 코인 수량 조회
    Integer findSpentCoinsByEntry(@Param("userId") long userId, @Param("couponId") int couponId);

    // 응모 내역 삭제
    int deleteRaffleEntry(@Param("userId") long userId, @Param("couponId") int couponId);

    // 특정 사용자의 모든 응모 내역 조회
    List<UserEntryDto> findEntriesByUserId(@Param("userId") long userId);

    // 쿠폰별 응모 현황 집계 조회
    List<CouponStatusDto> getCouponStatus();

    // 현재까지 지급된 코인의 총합 조회
    Integer getTotalIssuedCoins();

    // 사용자의 누적 획득 횟수 조회
    Integer getUserTotalAcquiredCount(@Param("userId") long userId);

    // 사용자의 누적 획득 횟수 증가
    int increaseUserTotalAcquiredCount(@Param("userId") long userId, @Param("amount") int amount);

    // 모든 사용자의 누적 획득 코인 현황 조회 메소드 (추가된 부분)
    List<UserAcquiredCoinDto> findAllUserAcquiredCounts();

    // 테스트용 : 잔여 코인 조회
    Integer getTotalCoins();

    // 테스트용: 전체 코인 수량 리셋
    void resetTotalCoinsForTest(@Param("amount") int amount);

    // 테스트용: 모든 응모 내역 삭제
    void deleteAllEntriesForTest();

    // 테스트용: 모든 사용자 코인 정보 삭제
    void deleteAllUserCoinsForTest();
}