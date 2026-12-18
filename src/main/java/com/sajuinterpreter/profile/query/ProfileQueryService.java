package com.sajuinterpreter.profile.query;

import com.sajuinterpreter.common.exception.BusinessException;
import com.sajuinterpreter.common.lock.UserRegistrationLock;
import com.sajuinterpreter.profile.ProfileErrorCode;
import com.sajuinterpreter.profile.entity.SajuProfile;
import com.sajuinterpreter.profile.entity.SajuProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 명식 조회 전용 서비스 (도메인 경계 진입점).
 *
 * 다른 도메인(saju, interpretation)이 명식 소유권을 확인하거나 명식 데이터가 필요할 때,
 * profile 의 Repository 를 직접 주입하지 않고 이 서비스를 통해 접근한다.
 *
 * 자기 도메인 Repository(SajuProfileRepository)에만 의존하는 leaf 서비스이다.
 * 무거운 서비스(SajuCalculationService, OrchestrationFacade 등)가 이 서비스를 호출해도
 * 이 서비스는 그들을 역참조하지 않으므로 빈 순환 의존이 발생하지 않는다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProfileQueryService {

    private final SajuProfileRepository sajuProfileRepository;
    private final UserRegistrationLock userRegistrationLock;

    /**
     * ID + 소유자로 활성 명식을 조회한다.
     *
     * 없으면 PROFILE_001 을 던진다. "명식 없음" 과 "소유권 없음" 을 구분하지 않는다
     * (다른 유저의 명식 존재 여부 자체를 노출하지 않기 위함).
     *
     * @param userId    소유자 유저 ID
     * @param profileId 명식 ID
     * @return 소유 + 활성 명식
     * @throws BusinessException PROFILE_001: 명식 없음 또는 소유권 없음
     */
    public SajuProfile getOwnedProfile(Long userId, Long profileId) {
        return sajuProfileRepository
                .findBySajuProfileIdAndUserIdAndIsDeletedFalse(profileId, userId)
                .orElseThrow(() -> new BusinessException(ProfileErrorCode.PROFILE_001));
    }

    /** 내부 쓰기 명령에서 소유 부모를 최신 조회하고 트랜잭션 종료까지 잠근다. */
    @Transactional
    public SajuProfile getOwnedProfileForUpdate(Long userId, Long profileId) {
        return sajuProfileRepository
                .findForUpdateBySajuProfileIdAndUserIdAndIsDeletedFalse(profileId, userId)
                .orElseThrow(() -> new BusinessException(ProfileErrorCode.PROFILE_001));
    }

    /** 이미 소유권을 검증해 등록된 백그라운드 작업이 최신 활성 명식을 다시 읽을 때 사용한다. */
    public Optional<SajuProfile> findActiveProfile(Long profileId) {
        return sajuProfileRepository.findBySajuProfileIdAndIsDeletedFalse(profileId);
    }

    /** 늦은 계산 결과 저장 전 회원 gate와 현재 profile 행을 같은 순서로 잠근다. */
    @Transactional
    public Optional<SajuProfile> lockActiveProfileForAsyncWrite(Long profileId) {
        Long ownerId = sajuProfileRepository.findBySajuProfileIdAndIsDeletedFalse(profileId)
                .map(SajuProfile::getUserId)
                .orElse(null);
        if (ownerId == null) return Optional.empty();
        userRegistrationLock.lock(ownerId);
        return sajuProfileRepository.findForUpdateBySajuProfileIdAndIsDeletedFalse(profileId)
                .filter(profile -> ownerId.equals(profile.getUserId()));
    }

    /** 회원가입 때 고정한 본인 명식. */
    public Optional<SajuProfile> findSelfProfile(Long userId) {
        return sajuProfileRepository.findByUserIdAndIsSelfTrueAndIsDeletedFalse(userId);
    }

    public Optional<SajuProfile> findRepresentativeProfile(Long userId) {
        return sajuProfileRepository.findByUserIdAndIsRepresentativeTrueAndIsDeletedFalse(userId);
    }

    /** 내부 연동에서 과거 삭제 데이터까지 포함해 식별자로 조회할 때 사용한다. */
    public Optional<SajuProfile> findByIdIncludingDeleted(Long profileId) {
        return sajuProfileRepository.findById(profileId);
    }

    /** 소유권과 활성 상태를 확인하되, 내부 조회 계약에 맞게 Optional로 돌려준다. */
    public Optional<SajuProfile> findOwnedActiveProfile(Long profileId, Long userId) {
        return sajuProfileRepository.findBySajuProfileIdAndUserIdAndIsDeletedFalse(profileId, userId);
    }

    /** 여러 명식 중 삭제되지 않은 것만 한 번에 읽는다. */
    public List<SajuProfile> findActiveProfiles(List<Long> profileIds) {
        return sajuProfileRepository.findAllById(profileIds).stream()
                .filter(profile -> !profile.isDeleted())
                .toList();
    }

    public List<SajuProfile> findUserProfilesNewestFirst(Long userId) {
        return sajuProfileRepository.findByUserIdAndIsDeletedFalseOrderByCreatedAtDesc(userId);
    }

    public List<SajuProfile> findSelfProfilesChangedAfter(Instant after) {
        return sajuProfileRepository
                .findByIsSelfTrueAndIsDeletedFalseAndBirthTimeChangedAtAfterOrderByBirthTimeChangedAtAsc(after);
    }

    /**
     * 명식 이름을 조회한다(알림 메시지 등 표시용). 소유권/삭제 여부를 따지지 않으며, 없으면 빈 Optional 을 반환한다.
     * 표시용이라 대상이 없어도 호출측이 폴백하면 되므로 예외를 던지지 않는다.
     */
    public Optional<String> findProfileName(Long profileId) {
        return sajuProfileRepository.findById(profileId).map(SajuProfile::getName);
    }

    /**
     * 행동 이벤트(saju_view)용 관계 버킷을 조회한다.
     *
     * 집계용이라 소유권/삭제 여부를 따지지 않고, 없으면 빈 Optional 을 돌려준다(예외 없음 —
     * best-effort 이벤트 경로에서 호출되므로 실패가 응답을 막으면 안 된다).
     *
     * 버킷 규칙(V162 key 체계 — 이벤트에는 라벨이 아니라 key 를 싣는다. 라벨은 어드민 웹이 변환):
     * - 프리셋 관계가 있으면 그 key(예: 'partner').
     * - 기타(직접입력)면 개별 자유 문구 대신 'custom' 으로 묶는다(자유 문구는 집계 카디널리티를 키워 통계가 흩어진다).
     * - 둘 다 없으면 빈 Optional(관계 미지정 — 이벤트 properties 에 relationship 을 넣지 않는다).
     */
    public Optional<String> findRelationshipBucketForEvent(Long profileId) {
        return sajuProfileRepository.findById(profileId).map(profile -> {
            if (profile.getRelationshipKey() != null && !profile.getRelationshipKey().isBlank()) {
                return profile.getRelationshipKey();
            }
            if (profile.getCustomRelationshipLabel() != null
                    && !profile.getCustomRelationshipLabel().isBlank()) {
                return "custom";
            }
            return null;
        });
    }
}
