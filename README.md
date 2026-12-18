# 도토리 사주 · Backend

**[실제 서비스 보기](https://saju.dotori-village.com/)** · [프론트엔드 소스](https://github.com/jjun0126/saju-interpreter-web-open)

사주 프로필·명식·AI 통변 요청과 결과, 회원·결제·알림 등을 처리하는 백엔드입니다.
실제 프로젝트에서 **프로필 등록·수정·조회, 홈 메뉴·이미지 제공, 화면 문구 조회, 알림함**의
API → 서비스 → 저장소 → 데이터 모델 흐름을 선별 공개했습니다.
계산·통변의 핵심 로직, 실제 재화 처리와 운영 정보는 비공개로 유지합니다.

## 기능별로 읽기

| 실제 기능 | API | 서비스·저장소 | 검토 포인트 |
|---|---|---|---|
| 프로필 등록·수정·대표 선택 | [ProfileManagementController](src/main/java/com/sajuinterpreter/profile/management/ProfileManagementController.java) | [관리 서비스](src/main/java/com/sajuinterpreter/profile/management/ProfileManagementService.java), [JPA 저장소](src/main/java/com/sajuinterpreter/profile/entity/SajuProfileRepository.java) | 입력 검증, 소유자 조건 조회, 회원 단위 잠금 경계, 등록·수정 트랜잭션 |
| 프로필 데이터 모델 | [요청](src/main/java/com/sajuinterpreter/profile/management/ProfileManagementRequest.java), [응답](src/main/java/com/sajuinterpreter/profile/management/ProfileManagementResponse.java) | [SajuProfile](src/main/java/com/sajuinterpreter/profile/entity/SajuProfile.java), [조회 서비스](src/main/java/com/sajuinterpreter/profile/query/ProfileQueryService.java) | 입력·응답·영속 엔티티의 역할 분리 |
| 홈 메뉴·표시 가격 | [HomeMenuController](src/main/java/com/sajuinterpreter/homemenu/HomeMenuController.java) | [메뉴 서비스](src/main/java/com/sajuinterpreter/homemenu/HomeMenuService.java), [메뉴 저장소](src/main/java/com/sajuinterpreter/homemenu/HomeMenuEntryRepository.java) | 활성 메뉴 정렬, 상품 정보와 이미지 메타데이터 결합 |
| 메뉴 이미지 응답 | [이미지 Controller](src/main/java/com/sajuinterpreter/homemenu/HomeMenuImageController.java) | [이미지 Service](src/main/java/com/sajuinterpreter/homemenu/HomeMenuImageService.java) | ETag·304, 버전별 캐시 정책과 메모리 캐시 |
| 화면 문구 조회 | [DisplayTextController](src/main/java/com/sajuinterpreter/displaytext/DisplayTextController.java) | [문구 Service](src/main/java/com/sajuinterpreter/displaytext/DisplayTextService.java) | locale 정규화와 기본 언어 fallback |
| 알림함 조회·읽음·삭제 | [NotificationController](src/main/java/com/sajuinterpreter/notification/NotificationController.java) | [알림 Service](src/main/java/com/sajuinterpreter/notification/NotificationService.java), [알림 저장소](src/main/java/com/sajuinterpreter/notification/entity/NotificationRepository.java) | 본인 범위 조회·변경, 조회 상한, 커밋 후 발행 경계 |

각 화면과 API의 연결은 **[소스 읽는 순서](docs/features.md)**에서 이어 볼 수 있습니다.

## 기술과 구조

| 구분 | 사용 기술 |
|---|---|
| 런타임·프레임워크 | Java 25 · Spring Boot 4 |
| 데이터 | PostgreSQL · Spring Data JPA · Flyway |
| 외부 연동·빌드 | WebClient · LLM API 연동 · Gradle |

Controller는 요청·응답, Service는 상태 변경과 트랜잭션, Repository는 영속 데이터 접근을 맡습니다.
공통 [ApiResponse](src/main/java/com/sajuinterpreter/common/response/ApiResponse.java)와 오류 계약을 사용하고,
생성 전용 감사와 수정 감사를 별도 기반 클래스로 표현합니다.

## 공개 형태

**실제 소스 41개**를 공개했습니다. 원문 37개와 일부 기능을 생략한 발췌본 4개를 구분합니다.
관리자·테스트 데이터 정리와 타 서비스 전용 처리 일부를 생략했고, 생성·계산·결제 등의 비공개 의존성은 import·호출 경계만 보이는 곳이 있습니다.
실행용 데모·대체 구현은 없으며 실행 설정·빌드 파일·마이그레이션·실제 데이터는 포함하지 않습니다.

[공개 범위·생략 지점](docs/publication-scope.md) · [파일 목록·체크섬](docs/source-manifest.json) · [이용 안내](NOTICE.md)
