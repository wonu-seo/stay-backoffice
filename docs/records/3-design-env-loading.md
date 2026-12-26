# [설계 결정] 앱은 `.env`를 `spring.config.import`로 읽는다

- 이슈: #3
- 날짜: 2026-12-26

## 상황

DB 비밀번호는 커밋하지 않는 `.env`에 둔다. Docker Compose는 `.env`를 자동으로 읽지만 Spring Boot는 읽지 않는다. 앱도 같은 값을 받아야 한다.

## 선택지

| 선택지 | 장점 | 단점 |
| --- | --- | --- |
| A. `application.yaml`에서 `spring.config.import: optional:file:.env[.properties]` | 값이 `.env` 한 곳에만 있다. `bootRun`과 IDE 실행 모두 추가 설정이 없다 | `.env`가 없으면 DB 접속 값이 비어 앱이 뜨지 않는다 |
| B. IntelliJ 실행 설정에 환경 변수 입력 | 설정 파일을 바꾸지 않는다 | 터미널 `bootRun`은 따로 설정해야 한다. 값이 두 곳에 생긴다 |
| C. 실행 전 터미널에서 `export` | 설정이 필요 없다 | 매번 해야 하고 잊기 쉽다 |

## 결정

A. `spring.config.import`로 `.env`를 읽는다.

## 이유

- compose와 앱이 같은 파일 하나를 쓴다.
- OS 환경 변수가 설정 파일보다 우선하므로, 배포 환경에서는 `.env` 없이 환경 변수로 값을 넣을 수 있다.

## 감수한 점

- `.env`가 없으면 앱이 시작 단계에서 실패한다. 로컬에서는 설정 누락을 빨리 알아챌 수 있어 받아들인다.
- `.env`를 properties 형식으로 읽으므로 값에 따옴표나 공백을 쓰면 compose와 해석이 달라질 수 있다.
