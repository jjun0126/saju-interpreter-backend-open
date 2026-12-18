package com.sajuinterpreter.profile.entity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

/**
 * 명식(사주 프로필) Repository.
 * 유저별 활성 명식 목록 조회, 대표 명식 조회.
 */
public interface SajuProfileRepository extends JpaRepository<SajuProfile, Long> {

    List<SajuProfile> findByUserIdAndIsDeletedFalseOrderByCreatedAtDesc(Long userId);

    Optional<SajuProfile> findByUserIdAndIsRepresentativeTrueAndIsDeletedFalse(Long userId);

    boolean existsByUserIdAndIsRepresentativeTrueAndIsDeletedFalse(Long userId);

    // 본인(is_self) 명식 조회/존재 확인(V142, 대표와 분리). 오늘의 운세·소개팅 기준 명식이며
    // 유저당 최대 1개다.
    Optional<SajuProfile> findByUserIdAndIsSelfTrueAndIsDeletedFalse(Long userId);

    boolean existsByUserIdAndIsSelfTrueAndIsDeletedFalse(Long userId);

    boolean existsByUserIdAndBirthDateAndBirthHourAndBirthMinuteAndGenderAndCalendarTypeAndIsDeletedFalse(
            Long userId, java.time.LocalDate birthDate, int birthHour, int birthMinute,
            Gender gender, CalendarType calendarType);

    boolean existsByUserIdAndBirthDateAndBirthHourAndBirthMinuteAndGenderAndCalendarTypeAndSajuProfileIdNotAndIsDeletedFalse(
            Long userId, java.time.LocalDate birthDate, int birthHour, int birthMinute,
            Gender gender, CalendarType calendarType, Long excludedProfileId);

    /**
     * ID + 소유자로 활성 명식 조회.
     * 소유권 검증과 명식 조회를 한 번의 쿼리로 처리한다.
     * 삭제된 명식은 조회하지 않는다.
     */
    Optional<SajuProfile> findBySajuProfileIdAndUserIdAndIsDeletedFalse(
            Long sajuProfileId, Long userId);

    /** 내부 명령이 소유권을 확인한 부모를 변경 완료까지 고정할 때 사용한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SajuProfile> findForUpdateBySajuProfileIdAndUserIdAndIsDeletedFalse(
            Long sajuProfileId, Long userId);

    /** 비동기 최종 writer가 현재 소유자와 입력을 한 행 잠금 아래 다시 확인할 때 사용한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SajuProfile> findForUpdateBySajuProfileIdAndIsDeletedFalse(Long sajuProfileId);

    /**
     * ID 로만 활성 명식 조회(소유권 검증 없음).
     *
     * 요약 스냅샷 재생성(SajuChartSummaryRefreshTrigger)처럼 이미 소유권이 확인된 흐름에서
     * 커밋 이후 비동기로 명식을 다시 읽을 때 쓴다. 그 시점에는 요청 사용자 컨텍스트가 없다.
     * 사용자 요청을 직접 처리하는 경로에서는 findBySajuProfileIdAndUserIdAndIsDeletedFalse 를 쓴다.
     */
    Optional<SajuProfile> findBySajuProfileIdAndIsDeletedFalse(Long sajuProfileId);

    /**
     * 지정 시각 이후 출생 정보(생시 등)가 변경된 본인(is_self) 활성 명식 목록(변경 시각 오름차순).
     *
     * 소개팅(saju-date) 생시 변경 전파의 워터마크 조회다(V198). V198 의 부분 인덱스
     * (is_self=true AND birth_time_changed_at IS NOT NULL)가 이 조회를 커버한다.
     * 오름차순인 이유: 수신 측이 목록의 마지막 changedAt 을 다음 워터마크로 쓴다.
     */
    List<SajuProfile> findByIsSelfTrueAndIsDeletedFalseAndBirthTimeChangedAtAfterOrderByBirthTimeChangedAtAsc(
            java.time.Instant after);
}
