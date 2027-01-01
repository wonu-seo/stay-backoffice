# [feat] 관리자 로그인과 권한

- 이슈: #11
- 마일스톤: `03-prototype-deploy`
- 브랜치: `feat/11-admin-login`

## 목표

관리자가 로그인해 JWT를 받고, JWT나 API 키가 없는 요청은 거부되는 상태를 만든다.

## 결정한 것

| 항목 | 결정 |
| --- | --- |
| JWT 검증 | Spring Security의 JWT 기능 → [기록](../records/11-design-jwt-verification.md) |
| 최초 운영자 계정 | 앱 시작 시 환경 변수로 생성 → [기록](../records/11-design-initial-operator.md) |
| 역할과 담당 숙소 | 요청마다 DB에서 조회 → [기록](../records/11-design-admin-lookup.md) |
| 역할 값 | `OPERATOR`(운영자), `PROPERTY_MANAGER`(숙소 관리자). `ADMIN`은 둘 다 관리자라 구분이 안 된다 |

JWT 사용, 만료 30분, 재발급 토큰 없음, 고정 API 키는 [`core-design.md`](../core-design.md) 4장에서 정했다.

## 처리 흐름

| 요청 | 흐름 |
| --- | --- |
| `POST /admin/login` | 계정 조회 → 비밀번호 해시 비교 → 관리자 `id`와 만료 시각을 담은 JWT 발급 |
| `/admin/**` | JWT 서명과 만료 확인 → `id`로 계정 조회 → 없으면 401 → 역할과 담당 숙소를 요청에 연결 |
| `/api/**` | 헤더의 API 키를 환경 변수 값과 비교 → 다르면 401 |
| `GET /actuator/health` | 인증 없이 허용 |
| 그 밖의 경로 | 거부 |

## 세부 사항 (제안)

구현하면서 바뀌면 이 표를 고친다.

| 항목 | 제안 | 이유 |
| --- | --- | --- |
| 의존성 | `spring-boot-starter-security`, `spring-boot-starter-security-oauth2-resource-server`와 각 테스트 스타터 | 버전을 Spring Boot가 관리한다 |
| 비밀번호 해시 | BCrypt | 결과가 60자라 `password_hash VARCHAR(100)`에 들어간다 |
| 서명 방식 | HS256 (대칭키) | 발급과 검증을 같은 앱이 한다 |
| 만료 허용 오차 | 0초 | 기본값은 60초다. 발급과 검증이 같은 서버라 시계 차이가 없다 |
| API 키 헤더 | `X-API-Key` | |
| 환경 변수 | `JWT_SECRET`, `API_KEY`, `INITIAL_OPERATOR_LOGIN_ID`, `INITIAL_OPERATOR_PASSWORD` | `.env.example`에는 이름만 적는다 |
| 키가 비어 있을 때 | 앱 시작 실패 | 빈 키로 실행되는 것을 막는다 |
| 로그인 실패 응답 | 아이디가 없을 때와 비밀번호가 틀릴 때 모두 같은 401 | 아이디가 있는지 알려 주지 않는다 |
| 세션, CSRF | 세션을 만들지 않고 CSRF 방어를 끈다 | 쿠키가 아니라 헤더로 인증한다 |

테이블은 바꾸지 않는다. `V2` 스크립트도 없다.

## 하지 않는 것

- 숙소 관리자 계정을 만드는 API (테스트 데이터로만 넣는다)
- 재발급 토큰, 로그아웃
- 로그인 시도 횟수 제한
- 숙소별 기능 API와 그 API의 자기 숙소 확인 (F1, F2 이슈부터 적용한다)

## 구현할 때 확인할 것

- 비밀번호 해시 비교는 CPU를 오래 쓴다. 트랜잭션 안에서 하면 그동안 DB 커넥션을 잡으므로 밖에서 한다.
- 아이디가 없을 때 해시 비교를 건너뛰면 응답 시간으로 아이디가 있는지 알 수 있다. 이때도 가짜 해시와 비교한다.
- 비밀번호, 토큰, API 키를 로그에 남기지 않는다.

## 완료 조건

- JWT 없이, 또는 만료되거나 위조된 JWT로 `/admin/**`를 호출하면 401이 나온다.
- API 키가 없거나 틀리면 `/api/**`가 401을 돌려준다.
- 계정을 삭제하면 만료 전 토큰이라도 다음 요청부터 401이 나온다.
- 역할이나 담당 숙소를 바꾸면 다음 요청부터 반영된다.
- 비밀번호, JWT 서명 키, API 키가 저장소에 없다.
