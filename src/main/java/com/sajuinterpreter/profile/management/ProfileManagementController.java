// 공개용 소스 발췌본입니다. 생략 범위는 docs/publication-scope.md를 참고하세요.
package com.sajuinterpreter.profile.management;

import com.sajuinterpreter.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import jakarta.validation.constraints.Positive;

/**
 * 명식(사주 프로필) CRUD 엔드포인트.
 *
 * 모든 엔드포인트는 USER 인증이 필요하다.
 * 소유권 검증은 Service 레벨에서 처리한다.
 *
 * - POST /api/profiles/create             -- 명식 등록
 * - GET  /api/profiles/my-list            -- 내 명식 목록
 * - GET  /api/profiles/relationship-options -- 관계 선택지(코드 카탈로그 기반, key+label)
 * - GET  /api/profiles/{id}/detail        -- 명식 상세
 * - POST /api/profiles/{id}/update        -- 명식 수정 (통변 존재 시 거부)
 * - POST /api/profiles/{id}/set-representative -- 대표 명식 설정
 * - POST /api/profiles/{id}/toggle-hidden -- 숨김 토글
 */
@RestController
@RequestMapping("/api/profiles")
@RequiredArgsConstructor
public class ProfileManagementController {

    private final ProfileManagementService profileManagementService;
    private final com.sajuinterpreter.saju.calculation.SajuCalculatorClient calculator;
    private final com.sajuinterpreter.relationshippreset.RelationshipPresetQueryService relationshipPresetQueryService;

    /**
     * 명식을 등록한다.
     */
    @PostMapping("/create")
    public ResponseEntity<ApiResponse<ProfileManagementResponse>> createProfile(
            @AuthenticationPrincipal Long currentUserId,
            @Valid @RequestBody ProfileManagementRequest request) {

        // 등록 트랜잭션/회원 잠금 전에 계산기 정본으로 윤달을 검증한다. 실패한 입력은 저장하지 않는다.
        if (request.calendarType() == com.sajuinterpreter.profile.entity.CalendarType.LUNAR_LEAP) {
            calculator.calculatePublicIlju(com.sajuinterpreter.profile.entity.SajuProfile.builder()
                    .birthDate(request.birthDate()).birthHour(-1).birthMinute(0)
                    .gender(request.gender()).calendarType(request.calendarType()).build());
        }
        ProfileManagementResponse response = profileManagementService.createProfile(currentUserId, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 내 명식 목록을 조회한다.
     * 삭제된 명식은 포함하지 않는다.
     * 유저당 5~10개 수준이므로 페이지네이션 없이 전체 반환.
     */
    @GetMapping("/my-list")
    public ResponseEntity<ApiResponse<List<ProfileManagementResponse>>> getMyProfiles(
            @AuthenticationPrincipal Long currentUserId) {

        List<ProfileManagementResponse> response = profileManagementService.getMyProfiles(currentUserId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 관계 선택지(프리셋 key + 표시 라벨 목록)를 조회한다.
     *
     * 선택지의 단일 출처는 relationship_preset 테이블이다(V197, 2026-08-12 어드민 관리 부활).
     * 어드민 "관계 관리"에서 추가·수정하면 배포 없이 이 목록에 반영된다. 테이블이 비어 있으면
     * 예전 코드 카탈로그(ProfileRelationshipKeyCatalog)로 폴백한다.
     * '기타(직접입력)'은 화면이 항상 별도로 덧붙인다.
     */
    @GetMapping("/relationship-options")
    public ResponseEntity<ApiResponse<List<ProfileRelationshipKeyCatalog.ProfileRelationshipOption>>> getRelationshipOptions() {
        return ResponseEntity.ok(ApiResponse.success(relationshipPresetQueryService.selectableProfileOptions()));
    }

    /**
     * 명식 상세를 조회한다.
     */
    @GetMapping("/{id}/detail")
    public ResponseEntity<ApiResponse<ProfileManagementResponse>> getProfileDetail(
            @AuthenticationPrincipal Long currentUserId,
            @PathVariable("id") @Positive Long profileId) {

        ProfileManagementResponse response = profileManagementService.getProfileDetail(currentUserId, profileId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 명식을 수정한다.
     * 통변(interpretation_results)이 존재하면 거부한다 (PROFILE_003).
     */
    @PostMapping("/{id}/update")
    public ResponseEntity<ApiResponse<ProfileManagementResponse>> updateProfile(
            @AuthenticationPrincipal Long currentUserId,
            @PathVariable("id") @Positive Long profileId,
            @Valid @RequestBody ProfileManagementRequest request) {

        ProfileManagementResponse response = profileManagementService.updateProfile(
                currentUserId, profileId, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
    // 공개용 발췌: 데이터 정리 기능 생략.

    // 공개용 발췌: 데이터 정리 기능 생략.


    /**
     * 대표 명식을 설정한다.
     * 기존 대표 명식이 있으면 해제하고 새 명식을 대표로 설정한다.
     */
    @PostMapping("/{id}/set-representative")
    public ResponseEntity<ApiResponse<ProfileManagementResponse>> setRepresentative(
            @AuthenticationPrincipal Long currentUserId,
            @PathVariable("id") @Positive Long profileId) {

        ProfileManagementResponse response = profileManagementService.setRepresentative(
                currentUserId, profileId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 명식 숨김을 토글한다.
     * 통변 존재 여부와 무관하게 허용한다.
     */
    @PostMapping("/{id}/toggle-hidden")
    public ResponseEntity<ApiResponse<ProfileManagementResponse>> toggleHidden(
            @AuthenticationPrincipal Long currentUserId,
            @PathVariable("id") @Positive Long profileId) {

        ProfileManagementResponse response = profileManagementService.toggleHidden(
                currentUserId, profileId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
