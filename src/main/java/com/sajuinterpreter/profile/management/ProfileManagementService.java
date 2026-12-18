// 공개용 소스 발췌본입니다. 생략 범위는 docs/publication-scope.md를 참고하세요.
package com.sajuinterpreter.profile.management;

import com.sajuinterpreter.common.exception.BusinessException;
import com.sajuinterpreter.common.exception.CommonErrorCode;
import com.sajuinterpreter.common.lock.UserRegistrationLock;
import com.sajuinterpreter.interpretation.query.InterpretationQueryService;
import com.sajuinterpreter.profile.ProfileErrorCode;
import com.sajuinterpreter.profile.entity.CalendarType;
import com.sajuinterpreter.profile.entity.Gender;
import com.sajuinterpreter.profile.entity.SajuProfile;
import com.sajuinterpreter.profile.entity.SajuProfileRepository;
import com.sajuinterpreter.saju.calculation.SajuCalculationPrewarmTrigger;
import com.sajuinterpreter.saju.summary.SajuChartSummaryRefreshTrigger;
import com.sajuinterpreter.share.ShareLinkMaintenanceService;
import com.sajuinterpreter.user.profile.UserProfileService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * 명식(사주 프로필) CRUD 서비스.
 *
 * 모든 조회/수정 메서드에서 소유권을 검증한다.
 * findBySajuProfileIdAndUserIdAndIsDeletedFalse()로 ID + 소유자를 한 번에 확인한다.
 * 조회 결과가 없으면 "명식 없음"과 "소유권 없음"을 구분하지 않고 PROFILE_001을 반환한다.
 * (다른 유저의 명식 존재 여부 자체를 노출하지 않기 위함)
 *
 * 수정/삭제 정책:
 * 명식 수정은 허용하되 기존 통변은 불변 명식 버전에 묶어 보존한다.
 * 통변(interpretation_results)이 존재하는 명식의 삭제만 PROFILE_003으로 막는다.
 * 숨김(toggle-hidden)과 대표 명식 설정(set-representative)도 통변 존재와 무관하게 허용한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProfileManagementService {

    private final SajuProfileRepository sajuProfileRepository;
    private final com.sajuinterpreter.relationshippreset.RelationshipPresetQueryService relationshipPresetQueryService;
    private final InterpretationQueryService interpretationQueryService;
    private final UserProfileService userProfileService;

    // 명식이 등록되거나 출생 정보가 바뀐 뒤 요약 스냅샷을 다시 만들게 하는 비동기 트리거.
    // 다른 빈이라 @Async self-invocation 문제가 없다.
    private final SajuChartSummaryRefreshTrigger sajuChartSummaryRefreshTrigger;

    // 명식이 등록되거나 출생 정보가 바뀐 뒤 일반 원국(단식) 계산을 미리 돌리게 하는 트리거.
    // 요약과 짝을 이룬다 - 요약은 목록 카드가, 원국은 상세 화면이 읽는다.
    private final SajuCalculationPrewarmTrigger sajuCalculationPrewarmTrigger;
    private final ShareLinkMaintenanceService shareLinkMaintenanceService;
    private final UserRegistrationLock userRegistrationLock;


    /**
     * 명식을 등록한다.
     *
     * birthHour 유효 범위(-1~23)를 검증한다.
     * DB CHECK 제약조건이 최종 방어선이지만, 서비스에서 먼저 거른다.
     *
     * @param userId  현재 로그인한 유저 ID
     * @param request 등록 요청
     * @return 생성된 명식 정보
     */
    @Transactional
    public ProfileManagementResponse createProfile(Long userId, ProfileManagementRequest request) {
        validateBirthHour(request.birthHour());
        validateBirthDate(request.birthDate());
        int birthMinute = resolveBirthMinute(request.birthHour(), request.birthMinute());

        boolean registeringSelf = request.isSelf();
        if (registeringSelf && !com.sajuinterpreter.auth.signup.SignupAgePolicy.allowsBirthYear(request.birthDate().getYear())) {
            throw new BusinessException(ProfileErrorCode.PROFILE_010);
        }
        ResolvedRelationship resolvedRelationship = resolveRelationship(
                request.relationshipKey(), request.customRelationshipLabel(), registeringSelf, null);
        // 본인으로 등록하면 대표도 함께 지정된다(본인 등록 시점엔 대표가 곧 본인).
        boolean registeringRepresentative = request.isRepresentative() || registeringSelf;

        // 회원 단위 트랜잭션 잠금 뒤 중복을 확인한다. 화면 사전검사만 두면 여러 탭/더블 클릭이
        // 동시에 exists=false를 보고 둘 다 INSERT할 수 있다. 이름·관계는 표시 정보라 동일성에서 뺀다.
        userRegistrationLock.lock(userId);
        if (sajuProfileRepository
                .existsByUserIdAndBirthDateAndBirthHourAndBirthMinuteAndGenderAndCalendarTypeAndIsDeletedFalse(
                        userId, request.birthDate(), request.birthHour(), birthMinute,
                        request.gender(), request.calendarType())) {
            throw new BusinessException(ProfileErrorCode.PROFILE_009);
        }

        // 본인은 유저당 최대 1개. 이미 있으면 등록을 거부한다(위조 방지: 임의 재등록 차단).
        // 코드 검증이 1차, DB 부분 유니크 인덱스(V142)가 동시 등록/직접 호출까지 막는 최종 방어선이다.
        if (registeringSelf
                && sajuProfileRepository.existsByUserIdAndIsSelfTrueAndIsDeletedFalse(userId)) {
            throw new BusinessException(ProfileErrorCode.PROFILE_004);
        }

        // 대표(기본 표시)는 본인(is_self)과 별개이며 아무 명식으로나 이동할 수 있다.
        // 새 명식을 대표로 등록하면 기존 대표를 먼저 해제한다. UPDATE를 flush한 뒤 INSERT해야
        // 활성 대표 1개 부분 유니크 인덱스와 충돌하지 않는다.
        if (registeringRepresentative) {
            sajuProfileRepository.findByUserIdAndIsRepresentativeTrueAndIsDeletedFalse(userId)
                    .ifPresent(existing -> {
                        existing.setRepresentative(false);
                        sajuProfileRepository.saveAndFlush(existing);
                    });
        }

        SajuProfile profile = SajuProfile.builder()
                .userId(userId)
                .name(request.name())
                .birthDate(request.birthDate())
                .birthHour(request.birthHour())
                .birthMinute(birthMinute)
                .gender(request.gender())
                .calendarType(request.calendarType())
                .relationshipKey(resolvedRelationship.relationshipKey())
                .customRelationshipLabel(resolvedRelationship.customRelationshipLabel())
                .isRepresentative(registeringRepresentative)
                .isSelf(registeringSelf)
                .build();
        sajuProfileRepository.save(profile);

        // 본인 등록 시에만 유저 stat(성별/출생연도)을 비어 있을 때 채운다(본인=신원 기준).
        // 대표는 아무 명식이나 될 수 있어 신원 통계의 출처로 쓰지 않는다.
        if (registeringSelf) {
            fillUserStatisticsFromProfile(userId, profile);
        }

        // 명식이 등록된 순간이 요약 스냅샷 파이프라인의 시작점이다. 본인 명식만이 아니라
        // 지인·친구 명식도 대상이다 - 명식 목록 카드가 모든 명식의 일주/신강약/용신을 그리므로,
        // 본인만 만들어 두면 목록 화면이 여전히 나머지를 계산기로 채워야 한다.
        // 커밋 이후에 실행된다(롤백되면 호출되지 않는다).
        sajuChartSummaryRefreshTrigger.scheduleAfterCommit(profile.getSajuProfileId());

        // 원국 상세 화면이 읽을 단식 계산도 등록 시점에 시작한다. 예전에는 브라우저가 원국 화면에
        // 들어와 POST /api/saju/{profileId}/calculate 를 부를 때까지 아무도 시작하지 않아,
        // 등록과 화면 진입 사이가 그대로 사용자 대기로 보였다(2026-08-24 dev 실측 27초).
        sajuCalculationPrewarmTrigger.scheduleAfterCommit(userId, profile.getSajuProfileId());

        log.info("[명식] 등록 완료. userId={}, profileId={}, isSelf={}, isRepresentative={}",
                userId, profile.getSajuProfileId(),
                profile.isSelf(), profile.isRepresentative());

        return toResponse(profile, false);
    }

    /**
     * 유저의 활성 명식 목록을 조회한다.
     * 삭제된 명식은 포함하지 않는다.
     * 유저당 5~10개 수준이므로 페이지네이션 없이 전체 반환한다.
     */
    public List<ProfileManagementResponse> getMyProfiles(Long userId) {
        List<SajuProfile> profiles = sajuProfileRepository
                .findByUserIdAndIsDeletedFalseOrderByCreatedAtDesc(userId);

        Set<Long> profileIdsWithInterpretation = interpretationQueryService
                .findProfileIdsWithInterpretation(profiles.stream()
                        .map(SajuProfile::getSajuProfileId)
                        .toList());

        return profiles.stream()
                .map(profile -> toResponse(profile,
                        profileIdsWithInterpretation.contains(profile.getSajuProfileId())))
                .toList();
    }

    /**
     * 명식 상세를 조회한다.
     * 소유권 검증 포함.
     */
    public ProfileManagementResponse getProfileDetail(Long userId, Long profileId) {
        SajuProfile profile = findOwnedProfile(userId, profileId);
        return toResponse(profile, hasInterpretation(profileId));
    }

    /**
     * 명식을 수정한다.
     * 계산 입력이 바뀌면 현재 원국 캐시를 새 입력으로 갱신하되, 기존 구매/궁합/수다방은
     * 각자 저장한 불변 명식 버전을 계속 사용한다.
     */
    @Transactional
    public ProfileManagementResponse updateProfile(Long userId, Long profileId,
                                                   ProfileManagementRequest request) {
        validateBirthHour(request.birthHour());
        validateBirthDate(request.birthDate());
        int birthMinute = resolveBirthMinute(request.birthHour(), request.birthMinute());

        SajuProfile profile = findOwnedProfile(userId, profileId);

        userRegistrationLock.lock(userId);
        // 중복 명식 방지의 목적은 같은 명식을 두 번 구매하고 한쪽을 환불 요청하는 일을 막는 것이다.
        // 그래서 출생 정보(생년월일·시·분·성별·역법)가 바뀌어 다른 명식과 같아지는 수정은 시간 정정이어도 막는다.
        // 출생 정보를 그대로 두고 이름·관계만 바꾸는 저장은 새 중복을 만들지 않으므로 검사하지 않는다.
        // 중복 검사가 생기기 전(2026-08-25 이전)에 이미 겹쳐 등록된 명식도 이름·관계는 고칠 수 있어야 하기 때문이다.
        boolean birthInformationChanged = !profile.getBirthDate().equals(request.birthDate())
                || profile.getBirthHour() != request.birthHour()
                || profile.getBirthMinute() != birthMinute
                || profile.getGender() != request.gender()
                || profile.getCalendarType() != request.calendarType();
        if (birthInformationChanged && sajuProfileRepository
                .existsByUserIdAndBirthDateAndBirthHourAndBirthMinuteAndGenderAndCalendarTypeAndSajuProfileIdNotAndIsDeletedFalse(
                        userId, request.birthDate(), request.birthHour(), birthMinute,
                        request.gender(), request.calendarType(), profileId)) {
            throw new BusinessException(ProfileErrorCode.PROFILE_009);
        }

        // 관계 확정은 본인 여부에 따라 달라지므로(본인 명식은 self 고정) 명식 조회 후에 수행한다.
        ResolvedRelationship resolvedRelationship = resolveRelationship(
                request.relationshipKey(), request.customRelationshipLabel(), profile.isSelf(),
                profile.getRelationshipKey());

        // 본인 명식(is_self)은 이름/생년월일/성별/역법이 잠긴다. 시간(birthHour/birthMinute)만 수정을 허용한다.
        // 자기신고 생년월일을 나중에 유리하게 바꾸는 게이밍을 막는 것이 목적이다. 정정은 관리자 경로로만.
        // (본인이 아닌 명식은 대표 여부와 무관하게 기존대로 전체 수정 가능하다.)
        if (profile.isSelf()) {
            boolean nameChanged = !profile.getName().equals(request.name());
            boolean birthDateChanged = !profile.getBirthDate().equals(request.birthDate());
            boolean genderChanged = profile.getGender() != request.gender();
            boolean calendarTypeChanged = profile.getCalendarType() != request.calendarType();
            if (nameChanged || birthDateChanged || genderChanged || calendarTypeChanged) {
                throw new BusinessException(ProfileErrorCode.PROFILE_005);
            }
        }

        boolean interpretationExists = hasInterpretation(profileId);
        boolean calculationInputChanged = !profile.getBirthDate().equals(request.birthDate())
                || profile.getBirthHour() != request.birthHour()
                || profile.getBirthMinute() != birthMinute
                || profile.getGender() != request.gender()
                || profile.getCalendarType() != request.calendarType();

        profile.update(
                request.name(),
                request.birthDate(),
                request.birthHour(),
                birthMinute,
                request.gender(),
                request.calendarType(),
                resolvedRelationship.relationshipKey(),
                resolvedRelationship.customRelationshipLabel()
        );

        if (calculationInputChanged) {
            // 소개팅도 본인 명식의 생시·분까지 사용한다. 본인 입력이 바뀌면 Date가 저장한
            // 개인 스냅샷·특징·쌍 점수를 다음 배치 시작 전에 전부 무효화하도록 워터마크를 남긴다.
            if (profile.isSelf()) {
                profile.markBirthTimeChanged(Instant.now());
            }
            // 현재 입력을 공유하는 링크만 새 계산 대상으로 돌린다. 이름·관계 표시 변경은
            // 원국 계산 입력이 아니므로 기존 공유 스냅샷을 그대로 둔다.
            shareLinkMaintenanceService.invalidateCompatibilitySnapshots(profileId);
            // 기존 구매는 불변 명식 버전을 보므로 현재 캐시 행을 안전하게 갱신할 수 있다.
            // 입력 해시가 다른 동안 조회·구매 API는 이 행을 현재 원국으로 제공하지 않는다.
            sajuChartSummaryRefreshTrigger.scheduleAfterCommit(profileId);
            sajuCalculationPrewarmTrigger.scheduleRefreshAfterCommit(userId, profileId);
        }

        log.info("[명식] 수정 완료. userId={}, profileId={}", userId, profileId);

        return toResponse(profile, interpretationExists);
    }
    // 공개용 발췌: 관리자 및 데이터 정리 기능 생략.


    /**
     * 대표 명식을 설정한다.
     * 기존 대표 명식이 있으면 해제하고 새 명식을 대표로 설정한다.
     * 유저당 is_representative=true 최대 1개를 코드에서 보장한다.
     *
     * 대표 변경은 앞으로 상품을 구매할 기본 명식만 바꾼다. 본인(is_self)과 기존 구매에
     * 저장된 불변 명식 버전은 변경하지 않는다.
     */
    @Transactional
    public ProfileManagementResponse setRepresentative(Long userId, Long profileId) {
        // 여러 탭/더블 클릭으로 동시에 서로 다른 대표를 고르는 요청을 회원 단위로 직렬화한다.
        // DB 부분 유니크 인덱스는 최종 방어선이고, 이 잠금이 정상 요청의 경합을 먼저 정리한다.
        userRegistrationLock.lock(userId);
        SajuProfile profile = findOwnedProfile(userId, profileId);

        // 대표는 본인 여부/관계와 독립된 기본 표시 포인터다. 기존 대표의 is_self와 관계값은
        // 건드리지 않고 대표 플래그만 해제한 뒤 선택한 명식으로 옮긴다.
        sajuProfileRepository.findByUserIdAndIsRepresentativeTrueAndIsDeletedFalse(userId)
                .filter(existing -> !existing.getSajuProfileId().equals(profileId))
                .ifPresent(existing -> {
                    existing.setRepresentative(false);
                    // 같은 flush에서 새 대표 UPDATE가 먼저 나가면 부분 유니크 인덱스와 충돌할 수 있다.
                    sajuProfileRepository.saveAndFlush(existing);
                });
        profile.setRepresentative(true);

        log.info("[명식] 대표 설정 완료. userId={}, profileId={}", userId, profileId);

        return toResponse(profile, hasInterpretation(profileId));
    }

    /**
     * 명식 숨김을 토글한다.
     * 숨김은 통변 존재 여부와 무관하게 허용한다.
     * (데이터 불일치가 발생하지 않으므로)
     */
    @Transactional
    public ProfileManagementResponse toggleHidden(Long userId, Long profileId) {
        SajuProfile profile = findOwnedProfile(userId, profileId);
        if (profile.isRepresentative()) {
            throw new BusinessException(ProfileErrorCode.PROFILE_007);
        }
        profile.toggleHidden();

        log.info("[명식] 숨김 토글. userId={}, profileId={}, isHidden={}",
                userId, profileId, profile.isHidden());

        return toResponse(profile, hasInterpretation(profileId));
    }
    // 공개용 발췌: 관리자 및 데이터 정리 기능 생략.


    // -- private 메서드 --

    /**
     * ID + 소유자로 활성 명식을 조회한다.
     * 없으면 PROFILE_001 (명식 없음 또는 소유권 없음을 구분하지 않음).
     */
    private SajuProfile findOwnedProfile(Long userId, Long profileId) {
        return sajuProfileRepository
                .findBySajuProfileIdAndUserIdAndIsDeletedFalse(profileId, userId)
                .orElseThrow(() -> new BusinessException(ProfileErrorCode.PROFILE_001));
    }

    /** 통변은 현재 캐시가 아니라 모든 불변 명식 버전을 기준으로 확인한다. */
    private boolean hasInterpretation(Long profileId) {
        return interpretationQueryService.existsBySajuProfileId(profileId);
    }
    // 공개용 발췌: 관리자 및 데이터 정리 기능 생략.


    /**
     * birthHour 유효 범위를 검증한다.
     * -1(시간 모름) 또는 0~23만 허용.
     */
    private void validateBirthHour(int birthHour) {
        com.sajuinterpreter.profile.validation.ProfileBirthInput.validateHour(birthHour);
    }

    private void validateBirthDate(java.time.LocalDate birthDate) {
        com.sajuinterpreter.profile.validation.ProfileBirthInput.validateDate(birthDate);
    }

    private int resolveBirthMinute(int birthHour, Integer birthMinute) {
        return com.sajuinterpreter.profile.validation.ProfileBirthInput.resolveMinute(birthHour, birthMinute);
    }

    /**
     * 관계 필드를 확정한다. 프리셋 key 와 기타(직접입력) 라벨은 상호 배타로 저장한다(V162 key 체계).
     *
     * 규칙:
     * - 본인 명식(isSelfProfile=true)은 입력값과 무관하게 항상 self key 로 고정한다.
     *   (본인 명식의 관계를 다른 값으로 바꾸는 우회를 막는다 - 2026-07-26 미해결 항목의 해소)
     * - 기타(직접입력) 라벨이 있으면 그것만 저장하고 key 는 비운다(둘 다 채우지 않는다).
     * - 기타 라벨이 없고 key 가 있으면 카탈로그 검증 후 key 만 저장한다.
     *   카탈로그에 없는 key, 또는 본인이 아닌 명식의 self key 는 PROFILE_008 로 거부한다.
     * - 둘 다 없으면 관계 미지정(둘 다 NULL). 관계는 선택 항목이라 미지정을 허용한다.
     */
    private ResolvedRelationship resolveRelationship(String relationshipKey, String customRelationshipLabel,
                                                     boolean isSelfProfile, String existingRelationshipKey) {
        if (isSelfProfile) {
            return new ResolvedRelationship(ProfileRelationshipKeyCatalog.SELF_RELATIONSHIP_KEY, null);
        }

        String trimmedCustomLabel = customRelationshipLabel == null ? null : customRelationshipLabel.trim();
        if (trimmedCustomLabel != null && !trimmedCustomLabel.isEmpty()) {
            validateCustomRelationshipLabelLength(trimmedCustomLabel);
            return new ResolvedRelationship(null, trimmedCustomLabel);
        }

        String trimmedRelationshipKey = relationshipKey == null ? null : relationshipKey.trim();
        if (trimmedRelationshipKey != null && !trimmedRelationshipKey.isEmpty()) {
            // 검증 출처는 relationship_preset 테이블(어드민 관리, V197). 비어 있으면 코드 카탈로그 폴백.
            boolean isCurrentPresetKey = relationshipPresetQueryService.isProfilePresetKey(trimmedRelationshipKey);
            // 비활성화한 옛 선택지는 새 등록에 쓰지 않되, 기존 명식 수정 시 같은 값을 보존한다.
            boolean isExistingRetiredKey = trimmedRelationshipKey.equals(existingRelationshipKey)
                    && ProfileRelationshipKeyCatalog.isPresetKey(trimmedRelationshipKey);
            boolean isUnknownKey = !isCurrentPresetKey && !isExistingRetiredKey;
            boolean isSelfKeyOnNonSelfProfile =
                    ProfileRelationshipKeyCatalog.SELF_RELATIONSHIP_KEY.equals(trimmedRelationshipKey);
            if (isUnknownKey || isSelfKeyOnNonSelfProfile) {
                throw new BusinessException(ProfileErrorCode.PROFILE_008);
            }
            return new ResolvedRelationship(trimmedRelationshipKey, null);
        }

        return new ResolvedRelationship(null, null);
    }

    // 직접입력 라벨 길이 방어(컬럼 길이 50 과 동일). Bean Validation(@Size)이 1차 방어선이고 이건 2차.
    private void validateCustomRelationshipLabelLength(String label) {
        if (label.length() > 50) {
            throw new BusinessException(CommonErrorCode.COMMON_001,
                    "customRelationshipLabel must be 50 characters or less");
        }
    }

    // 확정된 관계 필드 한 쌍(프리셋 key / 기타 직접입력 라벨). 항상 한쪽은 NULL 이다.
    private record ResolvedRelationship(String relationshipKey, String customRelationshipLabel) {
    }

    /**
     * 표시용 관계 라벨을 확정한다: 직접입력이 있으면 그 텍스트, 프리셋 key 가 있으면 카탈로그 라벨,
     * 둘 다 없으면 null(관계 미지정). 화면이 key -> label 매핑을 중복 보유하지 않게 서버가 확정해 내려준다.
     */
    private String resolveRelationshipDisplayLabel(SajuProfile profile) {
        if (profile.getCustomRelationshipLabel() != null) {
            return profile.getCustomRelationshipLabel();
        }
        return relationshipPresetQueryService.labelOf(profile.getRelationshipKey());
    }

    /**
     * 본인 명식 최초 등록 시, users.stat 컬럼이 비어있으면 명식에서 채운다.
     *
     * stat 컬럼 채우기 조건:
     * - stat_data_source가 null (아직 어디에서도 채워지지 않음)
     * - stat_data_source가 이미 있으면 덮어쓰지 않는다 (출처 혼합 방지)
     */
    private void fillUserStatisticsFromProfile(Long userId, SajuProfile profile) {
        // stat 컬럼은 user 도메인 소유. 채우기 정책(비어있을 때만, 덮어쓰지 않음)도 user 도메인이
        // 책임지므로 UserProfileService 에 위임한다 (UserRepository 직접 주입 제거).
        userProfileService.fillStatisticsFromProfileIfEmpty(
                userId,
                profile.getGender().name().toLowerCase(),
                profile.getBirthDate().getYear()
        );

        log.info("[명식] 본인 명식에서 유저 stat 채움 위임. userId={}", userId);
    }

    /**
     * SajuProfile Entity를 응답 DTO로 변환한다.
     */
    private ProfileManagementResponse toResponse(SajuProfile profile, boolean hasInterpretation) {
        return new ProfileManagementResponse(
                profile.getSajuProfileId(),
                profile.getName(),
                profile.getBirthDate(),
                profile.getBirthHour(),
                profile.getBirthMinute(),
                profile.getGender(),
                profile.getCalendarType(),
                profile.isRepresentative(),
                profile.isSelf(),
                profile.isHidden(),
                profile.getRelationshipKey(),
                profile.getCustomRelationshipLabel(),
                resolveRelationshipDisplayLabel(profile),
                hasInterpretation,
                profile.getCreatedAt()
        );
    }
}
