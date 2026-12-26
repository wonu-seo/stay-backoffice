# [chore] 개발 환경 세팅

- 이슈: #3
- 마일스톤: `00-setup`
- 브랜치: `chore/3-dev-environment-setup`

## 목표

로컬에서 Spring Boot 앱이 뜨고 Docker로 띄운 MySQL에 연결되는 상태를 만든다.

## 도구

| 구분 | 도구 |
| --- | --- |
| 지금 설치 | JDK 25 (Amazon Corretto), IntelliJ IDEA 무료판, Docker Desktop, DBeaver, Git, Claude Code |
| 선택 | Bruno (첫 API를 만들 때 설치해도 된다) |
| 설치하지 않음 | Gradle (Wrapper 사용), MySQL 서버 (Docker로 대체) |
| 나중 단계 | k6, VisualVM (기준 측정), Redis (캐시가 필요할 때) |

## 프로젝트 생성 옵션

| 항목 | 값 |
| --- | --- |
| 빌드 | Gradle, Groovy DSL, Gradle Wrapper 포함 |
| 언어 / 버전 | Java 25 (toolchain), Spring Boot 4.x |
| 패키지 | `com.staybackoffice` |
| 설정 파일 | `application.yaml` |
| 의존성 | Spring Web, Spring JDBC, MySQL Driver, Spring Boot Actuator |
| Lombok | 넣지 않음 |

## 할 일

| 항목 | 방법 |
| --- | --- |
| 프로젝트 생성 | Spring Initializr로 위 옵션대로 생성해 저장소 루트에 둔다 |
| MySQL | `compose.yaml`에 MySQL 8.4를 정의한다 (포트, 볼륨, 문자셋 `utf8mb4`, 타임존) |
| DB 접속 정보 | `application.yaml`은 환경 변수로 받는다. 비밀번호는 커밋하지 않는다 (`.env`는 `.gitignore`) |
| Actuator | `health` 엔드포인트만 노출한다 |
| IDE | Project SDK와 Gradle JVM을 Corretto 25로 맞춘다 |
| 확인 | DBeaver로 MySQL 접속, 앱 실행 후 `/actuator/health`에서 DB 상태 확인 |
| 기록 | `docs/records/3-design-local-mysql-docker.md`, `docs/records/3-design-env-loading.md` |

## 결정한 것

- 로컬 MySQL은 직접 설치하지 않고 Docker Compose로 띄운다. → [설계 결정 기록](../records/3-design-local-mysql-docker.md)
- 앱은 `.env`를 `spring.config.import`로 읽는다. → [설계 결정 기록](../records/3-design-env-loading.md)
- JPA와 MyBatis 중 무엇을 쓸지는 핵심 설계 단계에서 정한다. 이번에는 연결 확인에 필요한 JDBC만 넣는다.
- Lombok은 넣지 않는다.
- Actuator는 넣되 `health`만 노출한다. 다른 엔드포인트는 내부 정보가 노출될 수 있어 필요할 때 연다.

## 하지 않는 것

- 도메인 코드, 테이블 설계
- Redis, k6, 배포 설정
- 성능 측정 (로컬은 Docker VM을 거쳐 수치가 왜곡될 수 있다)

## 완료 조건

- `./gradlew bootRun`으로 앱이 뜬다.
- `docker compose up`으로 MySQL 8.4가 뜨고 DBeaver로 접속된다.
- `/actuator/health`가 `UP`이고 `db` 항목도 `UP`이다.
- 저장소에 비밀번호가 커밋되지 않는다.
