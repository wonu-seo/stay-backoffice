# [feat] API 점검용 화면

- 이슈: #23
- 마일스톤: `03-prototype-deploy`
- 브랜치: `feat/23-api-test-screen`

## 목표

작성한 API를 브라우저 화면에서 직접 호출해 점검할 수 있는 상태를 만든다. 실제 고객용 화면이 아니라, 개발자가 API를 확인하는 도구다.

## 결정한 것

| 항목 | 결정 |
| --- | --- |
| 화면 구성 | 사용자 화면(객실 찾기, 예약, 예약 내역)과 관리자 화면 |
| 점검 수단과 공개 범위 | 앱이 제공하는 정적 HTML, 배포한 서버에서도 연다 → [기록](../records/23-design-test-screen.md) |
| 사용자 인증 | 미리 만든 계정으로 로그인만 한다. 회원가입은 없다 → [기록](../records/23-design-customer-login.md) |
| 예약 가능한 재고 | 날짜를 고르면 예약할 수 있는 객실 타입과 남은 수량을 보여 준다 |
| API 키 | 화면에서는 쓰지 않고, 부하 테스트용으로 남긴다 |

## 화면

| 주소 | 내용 | 호출하는 API |
| --- | --- | --- |
| `/screen/booking.html` | 로그인 | `POST /api/login` |
| `/screen/booking.html` | 예약 가능한 객실 | `GET /api/room-types`, `POST /api/bookings` |
| `/screen/booking.html` | 내 예약 내역 | `GET /api/bookings`, `POST /api/bookings/{bookingNumber}/payments`, `POST /api/bookings/{bookingNumber}/cancel` |
| `/screen/admin.html` | 로그인 | `POST /admin/login` |
| `/screen/admin.html` | 숙소 | `POST /admin/properties`, `PUT /admin/properties/{id}` |
| `/screen/admin.html` | 숙소 관리자 | `POST /admin/property-managers` |
| `/screen/admin.html` | 객실 타입 | `POST /admin/properties/{id}/room-types`, `PUT /admin/room-types/{id}` |
| `/screen/admin.html` | 재고 | `PUT /admin/room-types/{id}/stocks` |
| `/screen/admin.html` | 예약 | `GET /admin/bookings`, `GET /admin/bookings/download`, `POST /admin/bookings/{bookingNumber}/cancel` |

만료는 API가 아니라 스케줄러가 처리한다. 결제하지 않은 예약은 결제 기한이 지난 뒤 1분 안에 만료로 바뀐다. 예약 내역을 새로고침해 확인한다.

## 새 API

| API | 호출 주체 | 응답 |
| --- | --- | --- |
| `POST /api/login` | 사용자 | 접근 토큰. 아이디나 비밀번호가 틀리면 401 |
| `GET /api/room-types?checkIn=&checkOut=` | 사용자, API 키 | 모든 날짜에 재고가 남은 객실 타입. 날짜가 잘못되면 400 |
| `GET /api/bookings` | 사용자 | 본인 예약. API 키로 호출하면 403 |

- 남은 수량은 기간 중 가장 적은 날짜의 값이다. 조회한 뒤 다른 예약이 먼저 들어가면 예약은 409가 된다.
- 두 목록은 최근 것부터 100개까지만 준다.

## DB 변경 (`V2__add_customer.sql`)

- `customer` 테이블을 만든다.
- `booking.customer_id`를 더한다. API 키로 만든 예약과 기존 예약은 비어 있다.
- 외래키 때문에 `customer_id` 인덱스가 생긴다. 내 예약 목록이 이 인덱스를 쓸 수 있다.

## 환경 변수

`.env`에 `INITIAL_CUSTOMER_LOGIN_ID`, `INITIAL_CUSTOMER_PASSWORD`를 더한다. 비어 있으면 사용자를 만들지 않고 앱은 그대로 시작한다.

## 세부 사항

| 항목 | 내용 | 이유 |
| --- | --- | --- |
| 보안 규칙 | `/screen/**`의 `GET`만 인증 없이 연다 | 정해 두지 않은 경로는 지금처럼 모두 거부한다 |
| 토큰 저장 | 탭을 닫으면 지워지는 `sessionStorage`에 둔다 | 브라우저에 오래 남기지 않는다 |
| 결과 표시 | 요청마다 응답 코드와 본문을 보여 준다 | 401, 403, 409 같은 실패도 점검 대상이다 |
| 입력값 출력 | `innerHTML`이 아니라 `textContent`로 넣는다 | 예약자 이름에 든 스크립트가 실행되지 않는다 |

## 하지 않는 것

- 회원가입, 비밀번호 찾기, 회원 정보 수정
- 관리자용 숙소, 객실 타입, 재고 조회 API
- 별도 프런트엔드 프로젝트
- 모의 결제 서버의 실패 조건을 바꾸는 화면
- 일부러 남겨 둔 문제(P1~P7)의 해결

## 알고 있는 한계

- 예약 가능한 객실 조회는 `room_stock`을 날짜로 찾는데, 기본키가 객실 타입부터 시작해 날짜만으로는 범위를 좁히기 어렵다. 데이터가 많아지면 느려질 것으로 예상한다. (미측정)
- HTTPS가 아니면 비밀번호와 토큰이 암호화되지 않은 채 전송된다. AWS 배포 작업에서 정한다.
- 로그인 시도 횟수를 제한하지 않는다. 관리자 로그인도 같다.

## 완료 조건

- 화면만으로 숙소 등록부터 예약, 결제, 취소, 검색, 다운로드까지 할 수 있다.
- 사용자가 API 키 없이 로그인해 예약 가능한 객실과 본인 예약을 볼 수 있다.
- 사용자는 다른 사람의 예약을 결제하거나 취소할 수 없다.
- 요청이 실패하면 응답 코드가 화면에 보인다.
- 비밀번호와 키가 코드와 저장소에 없다.
- 설계 결정 기록이 `docs/records/`에 있다.
