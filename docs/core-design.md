# 핵심 설계

- 이슈: #7
- 상태: 확정 (2026-12-27)
- 요구사항: [`requirements.md`](requirements.md)

성능 수치는 모두 미측정이다.

## 1. 결정 요약

| 항목 | 결정 | 기록 |
| --- | --- | --- |
| 데이터 접근 | MyBatis | [기록](records/7-design-mybatis.md) |
| 미결제 예약 만료 | 앱 안의 주기적 스케줄러 | [기록](records/7-design-expiry-scheduler.md) |
| 인덱스와 외래키 | 최소 인덱스, 외래키 사용 | [기록](records/7-design-index-and-foreign-key.md) |
| 예약 번호 | 내부 id와 분리 | [기록](records/7-design-booking-number.md) |
| 관리자 로그인 | JWT | [기록](records/7-design-jwt.md) |
| 다운로드 형식 | 엑셀(xlsx) | 이 문서 5장 |
| 결제 연동 코드 | 인터페이스로 분리 | 이 문서 6장 |
| 모의 결제 서버 | 같은 저장소의 별도 프로그램 | [기록](records/15-design-mock-server-location.md) |
| 만료 시 재고 복구 | SQL에서 1을 더한다 | [기록](records/17-design-stock-restore.md) |
| 이미 환불된 결제의 재환불 응답(409) | 환불 성공으로 본다 | [기록](records/19-design-refund-conflict.md) |
| 결제 기한이 지난 예약의 결제 | 만료 처리 전이어도 거절한다 | [기록](records/19-design-payment-deadline.md) |
| 취소할 수 있는 예약 | 확정된 예약만 | [기록](records/19-design-cancel-scope.md) |
| 결제 서버 호출 | JDK `HttpClient` | [기록](records/19-design-http-client.md) |
| 예약 검색 기간 | 체크인 날짜 | [기록](records/21-design-search-period.md) |
| 엑셀 파일 생성 | 전체를 메모리에서 만든다 (POI `XSSF`) | [기록](records/21-design-excel-writer.md) |
| 검색 조건 | 모두 선택 | [기록](records/21-design-optional-conditions.md) |
| API 점검 화면 | 앱이 제공하는 정적 HTML, 배포한 서버에서도 연다 | [기록](records/23-design-test-screen.md) |
| 사용자 인증 | 미리 만든 계정으로 로그인, 부하 테스트는 API 키 | [기록](records/23-design-customer-login.md) |
| Epic | 3개 | 이 문서 8장 |

## 2. 테이블

| 테이블 | 컬럼 |
| --- | --- |
| `property` | `id`, `name`, `created_at` |
| `room_type` | `id`, `property_id`, `name`, `price`, `created_at` |
| `room_stock` | `room_type_id`, `stay_date`, `total_quantity`, `remaining_quantity` |
| `booking` | `id`, `booking_number`, `customer_id`, `property_id`, `room_type_id`, `guest_name`, `check_in`, `check_out`, `status`, `amount`, `expires_at`, `created_at` |
| `payment` | `id`, `booking_id`, `status`, `amount`, `transaction_id`, `created_at` |
| `admin_user` | `id`, `login_id`, `password_hash`, `role`, `property_id` |
| `customer` | `id`, `login_id`, `password_hash` |

- 예약 한 건은 객실 하나다.
- `booking.id`는 내부에서만 쓰고, 외부에는 `booking_number`만 보인다. 형식은 `20261227-7K3F9Q`처럼 예약을 만든 날짜와 무작위 6자리다. 번호가 겹치면 고유키가 막고, 서버가 다시 만든다.
- `booking.property_id`는 `room_type`에서 알 수 있는 값을 중복 저장한 것이다. 숙소별 목록 검색에서 조인을 줄인다. 예약을 만들 때 서버가 `room_type`의 값을 복사한다.
- `booking.customer_id`는 예약한 사용자다. API 키로 만든 예약은 비어 있다.
- 숙소 관리자 한 명은 숙소 하나를 관리한다. 운영자는 `property_id`가 비어 있다.
- 최초 운영자 계정은 앱이 시작할 때 환경 변수로 만든다. ([기록](records/11-design-initial-operator.md))
- 숙소와 숙소 관리자 계정은 운영자가 API로 만든다. ([기록](records/13-design-property-onboarding.md))
- 금액은 원 단위 정수로 저장한다.
- `payment`에는 예약당 한 건 제약을 두지 않는다. 중복 결제(P4)를 재현하기 위해서다.

상태 값

| 테이블 | 값 |
| --- | --- |
| `booking` | `PENDING`(결제 대기), `CONFIRMED`(확정), `CANCELED`(취소), `EXPIRED`(만료) |
| `payment` | `APPROVED`(승인), `REFUNDED`(환불) |

역할 값 (`admin_user.role`): `OPERATOR`(운영자), `PROPERTY_MANAGER`(숙소 관리자)

## 3. 인덱스와 외래키

| 테이블 | 기본키 | 고유키 | 외래키 컬럼 |
| --- | --- | --- | --- |
| `property` | `id` | | |
| `room_type` | `id` | | `property_id` |
| `room_stock` | `room_type_id`, `stay_date` | | `room_type_id` |
| `booking` | `id` | `booking_number` | `property_id`, `room_type_id`, `customer_id` |
| `payment` | `id` | | `booking_id` |
| `admin_user` | `id` | `login_id` | `property_id` |
| `customer` | `id` | `login_id` | |

- MySQL InnoDB는 외래키 컬럼에 쓸 인덱스가 없으면 자동으로 만든다. `room_stock.room_type_id`는 기본키의 첫 컬럼이라 따로 만들지 않는다.
- 일부러 두지 않은 인덱스: 예약 검색용(기간, 상태), 만료 대상 조회용(상태, 만료 시각). 기준 측정 뒤에 정한다.

## 4. API

| 기능 | API | 호출 주체 |
| --- | --- | --- |
| 로그인 | `POST /admin/login` | 관리자 |
| F1 | `POST /admin/properties` | 운영자 |
| F1 | `PUT /admin/properties/{id}` | 관리자 |
| 숙소 관리자 계정 생성 | `POST /admin/property-managers` | 운영자 |
| F1 | `POST /admin/properties/{id}/room-types`, `PUT /admin/room-types/{id}` | 관리자 |
| F2 | `PUT /admin/room-types/{id}/stocks` | 숙소 관리자 |
| 사용자 로그인 | `POST /api/login` | 사용자 |
| 예약 가능한 객실 조회 | `GET /api/room-types` | 사용자, 예약 API |
| 내 예약 목록 | `GET /api/bookings` | 사용자 |
| F3 | `POST /api/bookings` | 사용자, 예약 API |
| F4 | `POST /api/bookings/{bookingNumber}/payments` | 사용자, 예약 API |
| F5 | 없음 (스케줄러) | 시스템 |
| F6 | `POST /api/bookings/{bookingNumber}/cancel`, `POST /admin/bookings/{bookingNumber}/cancel` | 사용자, 예약 API, 관리자 |
| F7 | `GET /admin/bookings` | 관리자 |
| F8 | `GET /admin/bookings/download` | 관리자 |

인증과 권한

- `/admin/**`: JWT 접근 토큰. 만료 30분, 재발급 토큰은 두지 않는다.
- `/api/**`: 사용자 JWT 또는 고정 API 키. 사용자는 본인 예약만 다룬다.
- `/screen/**`: 점검 화면 파일. 읽기(`GET`)만 인증 없이 연다.
- 숙소 관리자의 요청은 대상이 자기 숙소인지 서버에서 매번 확인한다. ([기록](records/13-design-own-property-check.md)) 역할과 담당 숙소는 토큰에 담지 않고 요청마다 DB에서 읽는다. ([기록](records/11-design-admin-lookup.md))
- JWT 서명 키와 API 키는 환경 변수로 넣고 저장소에 올리지 않는다. 비밀번호는 해시로 저장한다.

## 5. 목록 검색과 다운로드

- 두 기능은 같은 검색 조건 객체와 MyBatis SQL 조각을 함께 쓴다. 이전 회사에서 겪은 코드 중복을 줄이기 위해서다.
- 다운로드 형식은 엑셀(xlsx)이다. 관리자가 바로 열 수 있고, 요구사항의 100만 건 상한이 엑셀 시트의 행 한계를 기준으로 한다. CSV보다 파일 생성에 자원을 더 쓰는 점은 감수한다.
- 검색 조건과 응답 형식은 [계획 문서](plans/21-booking-list-and-download.md)에 있다.

## 6. 결제 연동

- 예약 코드는 결제 인터페이스(승인, 환불)만 안다.
- HTTP 호출, 요청·응답 형식 변환, 오류 변환은 구현체가 맡는다.
- 별도 Gradle 모듈로는 나누지 않는다. 지금 규모에 비해 관리 부담이 크다.
- 재시도와 타임아웃은 프로토타입에 넣지 않는다. 문제를 재현한 뒤 구현체에 더한다.
- 결제 서버 호출이 실패하면 502를 돌려주고 DB는 바꾸지 않는다.
- 모의 결제 서버는 `mock-payment/`에 별도 프로그램으로 둔다. API와 실패 조건은 [계획 문서](plans/15-mock-payment-server.md)에 있다.

## 7. 프로토타입 처리 흐름과 남겨 두는 문제

| 기능 | 처리 흐름 |
| --- | --- |
| 판매 수량 설정 | 한 트랜잭션에서 기간의 재고를 한 문장으로 바꾸고, 판매 수량이 예약된 수보다 적은 날짜가 있으면 전체를 되돌린다 ([기록](records/13-design-stock-quantity-change.md)) |
| 예약 생성 | 한 트랜잭션에서 날짜별 재고를 잠금 없이 읽고, 모두 남아 있으면 앱에서 계산한 값으로 갱신한 뒤 예약을 저장한다 |
| 결제 | 한 트랜잭션에서 예약 상태와 결제 기한을 확인하고 결제 서버를 호출한 뒤, 결제를 저장하고 예약을 확정으로 바꾼다 |
| 만료 | 1분마다 만료 시각이 지난 결제 대기 예약을 찾아, 한 트랜잭션에서 상태를 바꾸고 재고에 1을 더해 되돌린다 ([기록](records/17-design-stock-restore.md)) |
| 취소 | 한 트랜잭션에서 확정된 예약인지 확인하고, 승인된 결제를 모두 환불하고, 상태를 바꾸고, 재고를 되돌린다 |
| 목록 검색 | 조건에 맞는 건수를 세고 `LIMIT`, `OFFSET`으로 페이지를 읽는다 |
| 다운로드 | 결과를 모두 메모리에 읽어 요청 스레드에서 파일을 만든다 |

| 문제 | 남겨 두는 원인 (예상, 재현으로 확인) |
| --- | --- |
| P1 초과 예약 | 재고를 잠금 없이 읽고 계산한 값으로 덮어쓴다 |
| P2 연박 교착 | 만료 처리가 여러 예약의 재고를 한 트랜잭션에서 갱신해, 예약 생성과 잠금 순서가 엇갈릴 수 있다 |
| P3 만료와 승인 겹침 | 상태를 바꿀 때 현재 상태가 결제 대기인지 다시 확인하지 않는다 |
| P4 중복 결제 | 같은 요청을 구분하는 키가 없고, 예약당 승인 한 건 제약이 없다 |
| P5 결제 지연 전파 | 결제 응답을 기다리는 동안 트랜잭션이 DB 커넥션을 잡고 있다 |
| P6 느린 목록 | 검색용 인덱스가 없고, 뒤쪽 페이지는 앞의 행을 모두 읽고 버린다 |
| P7 대량 다운로드 | 결과 전체를 메모리에 올린다 |

결제와 취소를 구현하며 확인한 문제 (결제 정합성 Epic에서 다룬다, [계획 문서](plans/19-payment-and-cancel.md))

- 같은 예약의 결제가 동시에 두 번 오면 DB 교착으로 한쪽이 500이 되고, 그 승인은 DB에 남지 않는다.
- 같은 예약의 취소가 동시에 두 번 오면 재고가 두 번 늘어난다.
- 환불한 뒤 DB 트랜잭션이 되돌아가면 결제사와 DB가 어긋난다. (코드에서 예상, 재현하지 않음)

다운로드를 구현하며 확인한 문제 (무거운 작업의 영향 차단 Epic에서 다룬다, [계획 문서](plans/21-booking-list-and-download.md))

- 힙 512MB, 예약 10만 건에서 전체 다운로드가 메모리 부족으로 실패하고, 그 뒤 다른 요청도 응답하지 않았다.

예약 생성이 한 트랜잭션이므로 실패하면 모든 날짜가 함께 되돌아간다. P2의 "일부만 차감"은 롤백 누락이 아니라, 동시 갱신으로 일부 날짜의 값이 덮어써지는 형태로 나타날 것으로 예상한다.

## 8. Epic

| Epic | 문제 | 해당 기준 |
| --- | --- | --- |
| 예약 폭주와 목록 조회 | P1, P2, P6 | 동시성, 조회 성능 |
| 결제 정합성 | P3, P4 | 동시성, 외부 연동 실패 |
| 무거운 작업의 영향 차단 | P5, P7 | 조회 성능, 외부 연동 실패 |

## 9. 다음 단계로 넘기는 것

- `03-prototype-deploy`: 테이블 생성 스크립트 관리 방법, 모의 결제 서버의 위치와 규격([기록](records/15-design-mock-server-location.md)), 패키지 구조
- `04-baseline` 전: 응답 시간과 오류율 기준값
- `05-reproduce` 이후: 락 방식, 중복 결제 방지, 재시도와 타임아웃, 페이징과 인덱스, 다운로드 방식
