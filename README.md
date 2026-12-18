# 도토리 사주 · Backend

**[서비스 홈페이지 바로가기](https://saju.dotori-village.com/)**

사주 프로필·명식·AI 통변 요청과 결과, 회원·결제·알림 등의 기능을 처리하는 백엔드입니다.
이 저장소는 실제 프로젝트의 구현 방식을 보여주기 위해 **백엔드 소스 일부만 공개**한 포트폴리오입니다.
서비스 화면과 동작은 위 홈페이지에서 확인할 수 있습니다.

## 사용 기술

| 구분 | 기술 |
|---|---|
| 언어·런타임 | Java 25 |
| 프레임워크 | Spring Boot 4 |
| 데이터 | PostgreSQL · Spring Data JPA · Flyway |
| 외부 연동 | WebClient · LLM API 연동 |
| 빌드 | Gradle |

## 구현한 영역

- 회원·사주 프로필과 결과 데이터 관리
- AI 통변 요청·결과 처리와 외부 API 연동
- 결제·지갑·알림 등 서비스 기능
- 공통 응답·오류 계약 및 생성·수정 감사 이력

위 목록은 전체 프로젝트의 구현 영역이며, 핵심 도메인과 운영 정보를 제외한 아래 공통 코드만 공개합니다.

## 공개한 실제 소스

| 코드 | 살펴볼 내용 |
|---|---|
| [ApiResponse](src/main/java/com/sajuinterpreter/common/response/ApiResponse.java) | 제네릭 record로 성공·실패 응답 구조 통일 |
| [ErrorCode](src/main/java/com/sajuinterpreter/common/exception/ErrorCode.java) | 도메인별 오류 코드의 공통 계약 |
| [CommonErrorCode](src/main/java/com/sajuinterpreter/common/exception/CommonErrorCode.java) | HTTP 상태·오류 코드·메시지의 일관된 관리 |
| [BusinessException](src/main/java/com/sajuinterpreter/common/exception/BusinessException.java) | 비즈니스 예외를 통일하고 원인 체인 보존 |
| [RawJsonValue](src/main/java/com/sajuinterpreter/common/response/RawJsonValue.java) | 이미 검증·저장된 JSON의 응답 시 트리 재구성 비용 감소 |
| [BaseCreationEntity](src/main/java/com/sajuinterpreter/common/entity/BaseCreationEntity.java) | 생성 시각·주체를 관리하는 감사 기반 클래스 |
| [BaseAuditEntity](src/main/java/com/sajuinterpreter/common/entity/BaseAuditEntity.java) | 수정 감사가 필요한 데이터의 기반 클래스 |

7개 파일은 실제 원본 소스를 변경 없이 선별했습니다. [파일 목록과 체크섬](docs/source-manifest.json)을 제공합니다.
전체 소스·실행 설정·빌드 파일은 포함하지 않으며, 이 저장소만으로 서비스를 실행하는 구성은 아닙니다.

## 설계 방향

도메인별 패키지에서 Controller·Service·Persistence의 역할을 나누고 공통 API 응답과 오류 계약을 공유합니다.
생성 전용 데이터와 수정 가능한 데이터의 감사 필드를 별도 타입으로 표현합니다.
RawJsonValue는 이미 검증되어 저장된 JSON용 경계 타입이며, 임의 입력을 검증하는 용도는 아닙니다.

[프론트엔드 소스 일부 공개본](https://github.com/jjun0126/saju-interpreter-web-open) · [공개 범위와 이용 안내](NOTICE.md)

계산·통변의 핵심 로직과 운영 정보는 비공개로 유지합니다. 이 저장소는 원본과 독립적인 커밋 이력을 갖습니다.
