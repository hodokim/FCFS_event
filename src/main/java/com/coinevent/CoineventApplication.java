package com.coinevent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync // 비동기 기능 활성화
@SpringBootApplication
public class CoineventApplication {

	public static void main(String[] args) {
		SpringApplication.run(CoineventApplication.class, args);
	}

}