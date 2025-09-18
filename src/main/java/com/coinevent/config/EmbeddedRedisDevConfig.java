package com.coinevent.config;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import redis.embedded.RedisServer;

import java.io.IOException;

@Slf4j
@Profile("dev")
@Configuration
public class EmbeddedRedisDevConfig {

    private RedisServer redisServer;

    public EmbeddedRedisDevConfig() throws IOException {
        // RedisServer를 builder를 통해 생성하고, 메모리 설정을 추가합니다.
        this.redisServer = RedisServer.builder()
                .port(6379)
                .setting("maxheap 128M") // 메모리 사용량을 128MB로 제한합니다.
                .build();
    }

    @PostConstruct
    public void startRedis() {
        try {
            this.redisServer.start();
            log.info("Embedded Redis started for dev profile on port 6379 with 128M maxheap.");
        } catch (Exception e) {
            log.error("Could not start Embedded Redis for dev profile", e);
        }
    }

    @PreDestroy
    public void stopRedis() {
        if (this.redisServer != null && this.redisServer.isActive()) {
            this.redisServer.stop();
            log.info("Embedded Redis stopped for dev profile.");
        }
    }
}