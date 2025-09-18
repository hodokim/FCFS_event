package com.coinevent.controller;

import com.coinevent.mapper.EventMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import redis.embedded.RedisServer;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("이벤트 동시성 통합 테스트")
public class EventConcurrencyTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    @Autowired
    private EventMapper eventMapper;

    private static final String RAFFLE_COIN_POOL_KEY = "raffle_coin_pool";

    // 1. 내장 Redis 서버를 static으로 선언
    private static RedisServer redisServer;

    @BeforeAll
    static void startRedis() throws IOException {
        // 2. 테스트 클래스 실행 전에 내장 Redis를 시작
        redisServer = new RedisServer(63790); // 충돌하지 않을 임의의 포트
        redisServer.start();
    }

    @AfterAll
    static void stopRedis() {
        // 3. 테스트 클래스 종료 후에 내장 Redis를 종료
        if (redisServer != null) {
            redisServer.stop();
        }
    }

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        // 4. 실행된 Redis의 포트 정보를 스프링 설정에 동적으로 주입
        registry.add("spring.data.redis.host", () -> "localhost");
        registry.add("spring.data.redis.port", () -> String.valueOf(redisServer.ports().get(0)));
    }

    @BeforeEach
    void setUp() {
        // 각 테스트 메소드 실행 전에 데이터를 초기화
        redisTemplate.getConnectionFactory().getConnection().flushDb();
        eventMapper.deleteAllEntriesForTest();
        eventMapper.deleteAllUserCoinsForTest();
    }

    @Test
    @DisplayName("[실패 시나리오 포함] 100개의 코인을 130명의 유저가 동시에 요청 시, 정확히 100개만 소진된다")
    void acquireCoin_ConcurrencyTest() throws InterruptedException {
        // Given
        int totalCoins = 100;
        eventMapper.resetTotalCoinsForTest(totalCoins);
        redisTemplate.opsForValue().set(RAFFLE_COIN_POOL_KEY, String.valueOf(totalCoins));

        int numberOfThreads = 130;
        ExecutorService executorService = Executors.newFixedThreadPool(32);
        CountDownLatch latch = new CountDownLatch(numberOfThreads);
        AtomicInteger successCount = new AtomicInteger(0);

        // When
        for (int i = 0; i < numberOfThreads; i++) {
            long userId = i + 1;
            executorService.submit(() -> {
                try {
                    mockMvc.perform(post("/api/event/acquire-coin").param("userId", String.valueOf(userId)))
                            .andExpect(status().isOk());
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    // 실패는 예상된 결과
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executorService.shutdown();

        // Then
        String coinsLeftInRedis = redisTemplate.opsForValue().get(RAFFLE_COIN_POOL_KEY);
        // 비동기 DB 업데이트가 반영될 시간을 잠시 기다림
        Thread.sleep(1500);
        Integer coinsLeftInDb = eventMapper.getTotalCoins();
        Integer totalIssuedCoinsInDb = eventMapper.getTotalIssuedCoins();

        System.out.println("API 호출 성공 횟수: " + successCount.get());
        System.out.println("Redis에 남은 코인: " + coinsLeftInRedis);
        System.out.println("DB에 남은 코인: " + coinsLeftInDb);
        System.out.println("DB에 기록된 총 지급 코인: " + totalIssuedCoinsInDb);

        assertThat(successCount.get()).isEqualTo(totalCoins);
        assertThat(coinsLeftInRedis).isEqualTo("0");
        assertThat(coinsLeftInDb).isEqualTo(0);
        assertThat(totalIssuedCoinsInDb).isEqualTo(totalCoins);
    }
}