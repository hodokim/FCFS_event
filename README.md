# ☕️ 선착순 코인 이벤트 시스템

## 📖 프로젝트 개요

본 프로젝트는 **선착순 코인 지급 및 이를 활용한 경품 응모 이벤트**를 구현한 백엔드 시스템입니다. 대규모 트래픽이 예상되는 선착순 이벤트의 동시성 문제를 효과적으로 제어하기 위해 **Redis**를 도입했으며, 안정적인 데이터 관리를 위해 **PostgreSQL** 데이터베이스를 사용합니다.

핵심 목표는 race condition(경쟁 상태)을 방지하여 재고(코인)가 정확하게 관리되도록 하고, 사용자에게 빠르고 안정적인 서비스 경험을 제공하는 것입니다.

***

## ✨ 주요 기능

* **선착순 코인 획득**: 정해진 수량의 코인을 선착순으로 사용자에게 지급합니다. (사용자당 최대 3개)
* **휴가 쿠폰 응모**: 획득한 코인을 사용하여 휴가 쿠폰 경품에 응모합니다.
* **응모 철회**: 응모했던 내역을 철회하고 사용했던 코인을 돌려받습니다.
* **현황 조회**:
    * 특정 사용자의 응모 현황 조회
    * 휴가 쿠폰별 전체 응모 현황 조회
    * 사용자별 보유 코인 수량 조회
    * 전체 잔여 코인 및 사용자별 코인 획득 현황 조회

***

## 🛠️ 기술 스택

* **언어**: Java 17
* **프레임워크**: Spring Boot 3.5.4
* **데이터베이스**: PostgreSQL
* **인메모리 데이터 스토어**: Redis (동시성 제어)
* **ORM**: MyBatis
* **빌드 도구**: Maven
* **테스트**: JUnit 5, MockMvc

***

## 🏛️ 시스템 아키텍처

본 시스템은 동시성 제어를 위해 Redis를 적극적으로 활용하는 구조로 설계되었습니다.

1.  **코인 획득 요청 (Acquire Coin Request)**: 사용자가 코인 획득 API를 호출하면, 요청은 `EventController`에 도달합니다.
2.  **Redis를 통한 동시성 제어**: `EventService`는 Redis의 `INCR` 과 `DECR` 명령어를 사용하여 사용자의 코인 획득 시도와 전체 코인 수량 관리를 원자적으로 처리합니다. 이를 통해 여러 요청이 동시에 들어와도 데이터의 정합성을 유지하고, 정해진 수량 이상의 코인이 지급되는 것을 방지합니다.
3.  **비동기 데이터베이스 업데이트**: Redis에서 코인 획득이 성공적으로 처리되면, `@Async`를 통해 별도의 스레드에서 데이터베이스(`PostgreSQL`)에 사용자 코인 정보를 업데이트합니다. 이는 API의 응답 시간을 단축시켜 사용자 경험을 향상시킵니다.
4.  **데이터 조회**: 응모, 조회 등 다른 기능들은 `MyBatis`를 통해 데이터베이스와 통신하여 처리됩니다.

!(https://i.imgur.com/your-architecture-diagram.png)

***

## 🚀 API 명세

| 기능 | HTTP Method | URL | 요청 파라미터/본문 | 성공 응답 |
| :--- | :--- | :--- | :--- | :--- |
| **코인 획득** | `POST` | `/api/event/acquire-coin` | `userId` (RequestParam) | `코인이 성공적으로 획득되었습니다.` |
| **쿠폰 응모** | `POST` | `/api/event/enter` | `userId`, `couponId`, `coinAmount` (JSON) | `응모가 성공적으로 완료되었습니다.` |
| **응모 철회** | `POST` | `/api/event/withdraw` | `userId`, `couponId` (JSON) | `응모가 성공적으로 철회되었습니다.` |
| **사용자 응모 현황 조회** | `GET` | `/api/event/entries/user/{userId}` | - | 사용자의 응모 내역 리스트 (JSON) |
| **쿠폰별 응모 현황 조회** | `GET` | `/api/event/entries/coupons` | - | 전체 쿠폰의 응모 현황 (JSON) |
| **사용자 코인 수량 조회** | `GET` | `/api/event/coins/user/{userId}` | - | 사용자의 보유 코인 수량 |
| **전체 코인 현황 조회** | `GET` | `/api/event/coins/status` | - | 남은 코인, 사용자별 획득 현황 (JSON) |

*참고: `EventController.java`*

***

## 🏁 시작하기

### 1. 사전 요구사항

* Java 17
* Maven
* PostgreSQL
* Redis

### 2. 설치 및 실행

1.  **프로젝트 클론**
    ```bash
    git clone [https://github.com/hodokim/fcfs_event.git](https://github.com/hodokim/fcfs_event.git)
    cd FCFS_event-4bc0bc4317a54ca63254615004f40950f49a777c
    ```

2.  **데이터베이스 설정**
    `src/main/resources/application.properties` 파일에서 본인의 PostgreSQL 및 Redis 설정에 맞게 아래 정보를 수정합니다.
    ```properties
    # PostgreSQL
    spring.datasource.url=jdbc:postgresql://localhost:5432/coin
    spring.datasource.username=your_username
    spring.datasource.password=your_password

    # --- Redis ---
    spring.data.redis.host=localhost
    spring.data.redis.port=6379
    ```

3.  **애플리케이션 실행**
    *`dev` 프로파일로 실행 시 내장 Redis가 자동 실행됩니다.*
    ```bash
    ./mvnw spring-boot:run
    ```

***

## ✅ 테스트

본 프로젝트는 동시성 문제에 대한 안정성을 검증하기 위한 통합 테스트를 포함하고 있습니다.

* `EventControllerTest.java`: 각 API 엔드포인트의 기능 및 예외 처리를 검증하는 단위 테스트입니다.
* `EventConcurrencyTest.java`: 여러 스레드에서 동시에 코인 획득 API를 호출하여 Race Condition 발생 없이 재고가 정확하게 차감되는지를 검증하는 동시성 테스트입니다. 100개의 코인을 130명의 유저가 동시에 요청했을 때, 정확히 100개만 소진되는 시나리오를 테스트합니다.
