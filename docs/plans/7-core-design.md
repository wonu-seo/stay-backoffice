# [docs] 핵심 설계

- 이슈: #7
- 마일스톤: `02-core-design`
- 브랜치: `docs/7-core-design`

## 목표

프로토타입 구현을 시작할 수 있도록 데이터 구조, API, 처리 방식을 확정한다.

## 산출물

- [`docs/core-design.md`](../core-design.md)
- [`docs/records/7-design-mybatis.md`](../records/7-design-mybatis.md)
- [`docs/records/7-design-expiry-scheduler.md`](../records/7-design-expiry-scheduler.md)
- [`docs/records/7-design-index-and-foreign-key.md`](../records/7-design-index-and-foreign-key.md)
- [`docs/records/7-design-booking-number.md`](../records/7-design-booking-number.md)
- [`docs/records/7-design-jwt.md`](../records/7-design-jwt.md)

## 하지 않는 것

- 코드 구현, 성능 측정
- 동시성 제어, 재시도, 중복 결제 방지, 다운로드 부하 대책

## 완료 조건

- 이슈 범위의 각 항목이 `core-design.md`에 결정되어 있다.
- 주요 결정의 선택지, 이유, 감수한 점이 기록되어 있다.
- P1~P7의 원인이 프로토타입 어디에 남아 있는지 적혀 있다.
