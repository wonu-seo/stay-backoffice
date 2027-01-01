# [feat] 테이블 생성과 MyBatis 연결

- 이슈: #9
- 마일스톤: `03-prototype-deploy`
- 브랜치: `feat/9-schema-and-mybatis`

## 목표

빈 DB에서 앱을 실행하면 핵심 설계의 테이블 6개가 만들어지고, MyBatis로 읽고 쓸 수 있는 상태를 만든다.

## 결정한 것

| 항목 | 결정 |
| --- | --- |
| 작업 묶음 | 마일스톤으로만 묶는다. 프로토타입 이슈는 8개로 나누고 스레드도 이슈마다 연다 |
| 테이블 스크립트 | Flyway → [기록](../records/9-design-flyway.md) |
| 패키지 구조 | 기능별 → [기록](../records/9-design-package-structure.md) |

## 프로토타입 작업 순서

| 순서 | 작업 |
| --- | --- |
| 1 | 테이블 생성과 MyBatis 연결 (이 이슈) |
| 2 | 관리자 로그인과 권한 |
| 3 | 숙소·객실 타입·재고 관리 (F1, F2) |
| 4 | 모의 결제 서버 |
| 5 | 예약 생성과 만료 (F3, F5) |
| 6 | 결제와 취소 (F4, F6) |
| 7 | 예약 목록 검색과 다운로드 (F7, F8) |
| 8 | AWS 배포 |

4번은 앞 작업에 의존하지 않아 6번 전까지 아무 때나 할 수 있다.

## 할 일

| 항목 | 방법 |
| --- | --- |
| 의존성 | `spring-boot-starter-flyway`, `flyway-mysql`, `mybatis-spring-boot-starter` 4.1.0, `mybatis-spring-boot-starter-test` 4.1.0. Flyway 버전은 Spring Boot가 관리하는 값을 쓴다 |
| 테이블 | `src/main/resources/db/migration/V1__create_tables.sql` |
| MyBatis 설정 | 매퍼 XML은 `src/main/resources/mapper/<기능>/`에 둔다. `snake_case` 컬럼을 `camelCase` 필드에 자동으로 연결한다 |
| 매퍼 확인 | `property` 저장과 조회만 만들어 연결을 확인한다 |
| 테스트 | 로컬 Docker MySQL에서 실행한다 |

## 컬럼 타입 (제안)

핵심 설계는 컬럼 이름까지만 정했다. 구현하면서 바뀌면 이 표를 고친다.

| 대상 | 타입 | 이유 |
| --- | --- | --- |
| 모든 `id`와 참조 컬럼 | `BIGINT` | 기본키와 외래키의 타입이 같아야 한다. `id`는 자동 증가 |
| `price`, `amount` | `BIGINT` | 원 단위 정수라 소수가 필요 없다 |
| `total_quantity`, `remaining_quantity` | `INT` | |
| `stay_date`, `check_in`, `check_out` | `DATE` | 시각이 필요 없다 |
| `created_at`, `expires_at` | `DATETIME(6)` | 동시 요청의 순서를 확인할 때 초 단위로는 부족하다 |
| `booking_number` | `CHAR(15)` | 날짜 8자리, `-`, 무작위 6자리로 길이가 고정이다 |
| `status`, `role` | `VARCHAR(20)` | `ENUM`은 값을 추가할 때마다 테이블을 바꿔야 한다 |
| `name`, `guest_name` | `VARCHAR(100)` | |
| `login_id` | `VARCHAR(50)` | |
| `password_hash` | `VARCHAR(100)` | 해시 방식은 로그인 이슈에서 정한다 |
| `transaction_id` | `VARCHAR(64)` | 모의 결제 서버 규격을 정할 때 다시 확인한다 |

- `admin_user.property_id`만 비어 있을 수 있다. 나머지 컬럼은 모두 `NOT NULL`로 한다.
- 잘못된 수량이나 상태를 막는 `CHECK` 제약은 두지 않는다. 정합성이 깨지는 모습을 재현한 뒤 정한다.

## 하지 않는 것

- 로그인, 예약, 결제 등 기능과 API 구현
- 예약 검색용, 만료 대상 조회용 인덱스
- 대량 데이터 생성, 성능 측정

## 완료 조건

- 빈 DB에서 앱을 실행하면 테이블 6개와 `flyway_schema_history`가 생긴다.
- 앱을 다시 실행해도 `V1`이 다시 실행되지 않는다.
- 기본키, 고유키, 외래키가 [`core-design.md`](../core-design.md) 3장과 같다.
- `property`를 저장하고 다시 조회하는 테스트가 통과한다.
