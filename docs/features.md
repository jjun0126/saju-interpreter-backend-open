# 화면에서 API까지 읽는 순서

[실제 홈페이지](https://saju.dotori-village.com/)의 기능을 보면서 아래 순서로 코드를 검토할 수 있습니다.
링크는 각 공개 저장소의 실제 파일로 연결됩니다. 계산·통변 핵심 구현과 운영 환경은 제외했습니다.

## 1. 홈 메뉴

프론트 [홈 페이지](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/pages/index.vue)에서
[HomeEntryCardGrid](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/components/home/HomeEntryCardGrid.vue)를 조합합니다.
[useHomeMenu](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/composables/content/useHomeMenu.ts)는 공개 메뉴 데이터를 조회합니다.
백엔드 [HomeMenuController](https://github.com/jjun0126/saju-interpreter-backend-open/blob/main/src/main/java/com/sajuinterpreter/homemenu/HomeMenuController.java) →
[HomeMenuService](https://github.com/jjun0126/saju-interpreter-backend-open/blob/main/src/main/java/com/sajuinterpreter/homemenu/HomeMenuService.java)는
활성 메뉴·상품 정보·이미지 메타데이터를 결합합니다.
상품 가격은 표시 계약이며 결제 승인·재화 처리 코드는 포함하지 않습니다.

## 2. 사주 프로필 등록·수정

[입력 화면](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/pages/profiles/create.vue)의 `onSubmit`에서
[useProfile](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/composables/profile/useProfile.ts)의 `createProfile`/`updateProfile`로 요청을 전달합니다.
백엔드 [ProfileManagementController](https://github.com/jjun0126/saju-interpreter-backend-open/blob/main/src/main/java/com/sajuinterpreter/profile/management/ProfileManagementController.java)는 요청을 검증하고,
[ProfileManagementService](https://github.com/jjun0126/saju-interpreter-backend-open/blob/main/src/main/java/com/sajuinterpreter/profile/management/ProfileManagementService.java)는
중복·대표 프로필·소유권을 확인하고 트랜잭션 안에서 저장합니다.
[SajuProfileRepository](https://github.com/jjun0126/saju-interpreter-backend-open/blob/main/src/main/java/com/sajuinterpreter/profile/entity/SajuProfileRepository.java)와
[SajuProfile](https://github.com/jjun0126/saju-interpreter-backend-open/blob/main/src/main/java/com/sajuinterpreter/profile/entity/SajuProfile.java)에서 조회 계약·저장 모델을 볼 수 있습니다.
계산기 호출 및 커밋 후 계산/요약 트리거의 구현은 비공개입니다.

## 3. 프로필 목록·대표 선택

[목록 페이지](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/pages/profiles/index.vue)는
검색·정렬·대표 선택·숨김·복원과 목록의 조회 상태를 조합합니다.
[ProfileListCard](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/components/profile/ProfileListCard.vue)는 표시와 이벤트를 맡고,
[useProfileSummaryLoading](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/composables/profile/useProfileSummaryLoading.ts)은
요약 조회·미완료 상태·완료 신호 이후 갱신을 관리합니다.
`setRepresentative`는 백엔드 관리 서비스에서 기존 대표를 해제한 뒤 새 대표를 지정합니다.
테스트 데이터 정리 UI와 처리 코드는 공개본에서 생략했습니다.

## 4. 사주 결과 화면

[사주 상세 페이지](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/pages/saju/%5BprofileId%5D.vue)는
프로필·저장된 결과·완료 상태를 조회하고, 페이지 대상이나 로그인 세대가 달라진 응답이 화면을 덮지 않게 합니다.
[DotoriSajuSnapshotView](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/components/saju/detail/DotoriSajuSnapshotView.vue)에서
원국·대운·연도 선택과 표시 데이터를 조합하고,
[DotoriNatalChartCard](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/components/saju/detail/DotoriNatalChartCard.vue)가 명식 UI를 그립니다.
[PurchasedReadingDetail](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/components/interpretation/PurchasedReadingDetail.vue)은
이미 저장된 풀이의 표시·조회 상태를 관리합니다.
이 부분은 서버 결과를 소비하는 UI이며, 명리 판정 산식·통변 프롬프트·생성 파이프라인의 구현은 포함하지 않습니다.

## 5. 알림함

[알림 페이지](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/pages/notifications/index.vue) →
[useRecentNotifications](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/composables/notifications/useRecentNotifications.ts) →
[useNotifications](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/composables/notifications/useNotifications.ts)에서 조회 흐름을 볼 수 있습니다.
백엔드 [NotificationController](https://github.com/jjun0126/saju-interpreter-backend-open/blob/main/src/main/java/com/sajuinterpreter/notification/NotificationController.java) →
[NotificationService](https://github.com/jjun0126/saju-interpreter-backend-open/blob/main/src/main/java/com/sajuinterpreter/notification/NotificationService.java) →
[NotificationRepository](https://github.com/jjun0126/saju-interpreter-backend-open/blob/main/src/main/java/com/sajuinterpreter/notification/entity/NotificationRepository.java)는
인증된 회원 ID 범위에서 조회·읽음·삭제를 처리합니다.
프론트의 [useNotificationCenter](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/composables/notifications/useNotificationCenter.ts)는 알림 클릭 후 관련 결과로 이동합니다.
실제 Push 전송과 관리자 발송 구현은 공개하지 않습니다.

## 공통 컴포넌트와 전역 CSS

페이지와 카드가 참조하는 `--dotori-*` 토큰·공통 클래스는
[tailwind.css](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/assets/css/tailwind.css),
입력 요소는 [input.css](https://github.com/jjun0126/saju-interpreter-web-open/blob/main/app/assets/css/input.css)에서 확인할 수 있습니다.
공통 아코디언·확인 창과 실제 화면 컴포넌트를 함께 공개했습니다. 원본의 화면·CSS는 수정하지 않았습니다.
