# [feat] API 점검용 화면

- 이슈: #23
- 마일스톤: `03-prototype-deploy`
- 브랜치: `feat/23-api-test-screen`

## 목표

작성한 API를 브라우저 화면에서 직접 호출해 점검할 수 있는 상태를 만든다.

요구사항에서 뺀 고객 서비스용 화면이 아니라, 개발자가 API를 확인하는 도구다.

## 결정한 것

| 항목 | 결정 |
| --- | --- |
| 화면 구성 | 사용자 화면(예약, 예약 내역)과 관리자 화면 |
| 예약 내역 조회 | 예약 번호로 한 건을 조회하는 API를 새로 만든다 |
| 점검 수단과 공개 범위 | 앱이 제공하는 정적 HTML, 배포한 서버에서도 연다 → [기록](../records/23-design-test-screen.md) |
| 숙소, 객실 타입, 재고 조회 API | 만들지 않는다. 등록할 때 받은 번호를 입력한다 |

## 화면

| 주소 | 내용 | 호출하는 API |
| --- | --- | --- |
| `/screen/booking.html` | 예약 | `POST /api/bookings`, `POST /api/bookings/{bookingNumber}/payments` |
| `/screen/booking.html` | 예약 내역 | `GET /api/bookings/{bookingNumber}`(신규), 결제, `POST /api/bookings/{bookingNumber}/cancel` |
| `/screen/admin.html` | 로그인 | `POST /admin/login` |
| `/screen/admin.html` | 숙소 | `POST /admin/properties`, `PUT /admin/properties/{id}` |
| `/screen/admin.html` | 숙소 관리자 | `POST /admin/property-managers` |
| `/screen/admin.html` | 객실 타입 | `POST /admin/properties/{id}/room-types`, `PUT /admin/room-types/{id}` |
| `/screen/admin.html` | 재고 | `PUT /admin/room-types/{id}/stocks` |
| `/screen/admin.html` | 예약 | `GET /admin/bookings`, `GET /admin/bookings/download`, `POST /admin/bookings/{bookingNumber}/cancel` |

만료는 API가 아니라 스케줄러가 처리한다. 결제하지 않은 예약을 10분 뒤 예약 내역에서 다시 조회해 확인한다.

## 새 API

`GET /api/bookings/{bookingNumber}` (API 키 필요)

| 응답 코드 | 경우 |
| --- | --- |
| 200 | 예약 번호, 객실 타입 번호, 예약자 이름, 체크인, 체크아웃, 상태, 금액, 결제 기한 |
| 401 | API 키가 없거나 틀림 |
| 404 | 없는 예약 번호 |

`BookingMapper.findByBookingNumber`를 다시 쓴다. `booking_number`에 고유키가 있어 테이블과 인덱스는 바꾸지 않는다.

## 세부 사항 (제안)

구현하면서 바뀌면 이 표를 고친다.

| 항목 | 제안 | 이유 |
| --- | --- | --- |
| 화면 기술 | 앱이 제공하는 정적 HTML과 JavaScript | 별도 빌드와 서버가 없고, 주소가 같아 CORS 설정이 필요 없다 |
| 보안 규칙 | `/screen/**`의 `GET`만 인증 없이 연다 | 정해 두지 않은 경로는 지금처럼 모두 거부한다 |
| API 키와 토큰 | 키는 사람이 입력하고, 둘 다 탭을 닫으면 지워지는 `sessionStorage`에 둔다 | 코드와 저장소에 비밀 값을 남기지 않는다 |
| 예약 내역 목록 | 예약 번호만 `localStorage`에 두고, 상태는 매번 서버에서 읽는다 | 회원 기능이 없어 서버는 누구의 예약인지 모른다 |
| 결과 표시 | 요청마다 응답 코드와 본문을 보여 준다 | 401, 403, 409 같은 실패도 점검 대상이다 |
| 입력값 출력 | `innerHTML`이 아니라 `textContent`로 넣는다 | 예약자 이름에 든 스크립트가 실행되지 않는다 |

## 하지 않는 것

- 숙소, 객실 타입, 재고 조회 API
- 고객 회원 가입과 로그인
- 별도 프런트엔드 프로젝트
- 모의 결제 서버의 실패 조건을 바꾸는 화면
- 일부러 남겨 둔 문제(P1~P7)의 해결

## 알고 있는 한계

- API 키를 아는 사람은 예약 번호만으로 누구의 예약이든 조회하고 취소할 수 있다. 취소는 지금도 그렇다.
- API 키는 원래 서버끼리 쓰는 값이다. 브라우저에 넣는 방식은 점검용으로만 쓴다.
- HTTPS가 아니면 입력한 API 키와 비밀번호가 암호화되지 않은 채 전송된다. AWS 배포 작업에서 정한다.

## 완료 조건

- 화면만으로 숙소 등록부터 예약, 결제, 취소, 검색, 다운로드까지 할 수 있다.
- 예약 번호로 현재 상태를 확인할 수 있다.
- 요청이 실패하면 응답 코드가 화면에 보인다.
- API 키와 비밀번호가 코드와 저장소에 없다.
- 설계 결정 기록이 `docs/records/`에 있다.
