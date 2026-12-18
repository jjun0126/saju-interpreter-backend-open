package com.sajuinterpreter.profile.entity;

import com.sajuinterpreter.common.entity.BaseAuditEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDate;

/**
 * 유저가 입력한 명식 정보.
 * 본인 + 가족/연인 명식 여러 개 등록 가능.
 * birth_hour -1은 시간 모름을 의미한다.
 */
@Entity
@Table(name = "saju_profiles")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class SajuProfile extends BaseAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "saju_profile_id")
    private Long sajuProfileId;

    // 회원 FK. 연관 객체 매핑 대신 식별자 값만 보유한다.
    // 회원 정보가 필요하면 UserService 로 명시적으로 조회한다 (쿼리 발생 시점이 코드에 드러난다).
    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    // -1: 시간 모름, 0~23: 시(hour)
    @Column(name = "birth_hour", nullable = false)
    private int birthHour;

    // 분(0~59). 계산기는 hourDate 를 HHmm 으로 받아 서머타임/표준시 보정에 분까지 쓴다.
    // 원래 미리보기/테스트 경로 전용의 비영속(@Transient) 값이었으나, 분에 따라 시주가 갈리는
    // 경계 시각이 있어 명식에도 저장하도록 컬럼으로 승격했다(V89, 2026-07-06).
    // 시간 모름(birth_hour = -1)이면 0 을 유지한다(서비스가 강제).
    @Column(name = "birth_minute", nullable = false)
    @Builder.Default
    private int birthMinute = 0;

    /** 기본은 23:30 일진 변경. VOC 정정은 관리자 경로에서만 허용한다. */
    @Column(name = "day_boundary_at_2330", nullable = false)
    @Builder.Default
    private boolean dayBoundaryAt2330 = true;

    public void updateDayBoundary(boolean dayBoundaryAt2330) {
        this.dayBoundaryAt2330 = dayBoundaryAt2330;
    }

    @Enumerated(EnumType.STRING)
    @Column(name = "gender", nullable = false, length = 10)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(name = "calendar_type", nullable = false, length = 15)
    private CalendarType calendarType;

    // 관계 프리셋 key: 이 명식이 "누구 것"인지(self/family/partner/spouse/friend/colleague).
    // V162 에서 한글 라벨 저장을 폐기하고 영어 key 저장으로 전환했다. 선택지와 라벨의 단일 출처는
    // ProfileRelationshipKeyCatalog(코드 고정)이며, 저장 전 카탈로그 검증을 거친다(PROFILE_008).
    // 프리셋에서 고른 경우에만 값이 있고, 기타(직접입력)이거나 아직 안 골랐으면 NULL 이다.
    // 기타 라벨은 customRelationshipLabel 에 저장한다.
    @Column(name = "relationship_key", length = 30)
    private String relationshipKey;

    // 기타(직접입력) 관계 라벨. 손님이 프리셋에 없는 관계를 직접 적은 값(예: "10년지기 룸메이트").
    // 이 값이 있으면 relationshipKey 는 NULL 이고, 표시용 관계는 이 값을 쓴다(궁합 V82 와 동일한 형태).
    @Column(name = "custom_relationship_label", length = 50)
    private String customRelationshipLabel;

    // 대표(기본 표시) 명식 여부. 유저당 최대 1개지만 아무 명식으로나 이동 가능하다(채팅/사주 기본 표시용).
    @Column(name = "is_representative", nullable = false)
    @Builder.Default
    private boolean isRepresentative = false;

    // 본인 명식 여부(V142, 대표와 분리). 유저당 최대 1개이며 최초 등록 시 고정된다
    // (생년월일/성별/역법 잠금 대상). 오늘의 운세·소개팅 매칭이 이 명식을 기준으로 한다.
    // 위조 방지를 위해 등록 후 변경/삭제가 막히므로 별도 setter 를 두지 않는다(빌더로만 설정).
    @Column(name = "is_self", nullable = false)
    @Builder.Default
    private boolean isSelf = false;

    @Column(name = "is_hidden", nullable = false)
    @Builder.Default
    private boolean isHidden = false;

    // soft delete
    @Column(name = "is_deleted", nullable = false)
    @Builder.Default
    private boolean isDeleted = false;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    // 본인(is_self) 명식의 출생 정보(생시 등)가 실제로 변경된 마지막 시각(V198).
    // 소개팅(saju-date)이 이 시각을 워터마크로 당겨가 해당 회원을 신규 신청자로 취급한다
    // (스냅샷·특징 재추출 + 쌍 점수 삭제 + 재계산. 제외 이력·쿨다운·진행 중 제안은 유지).
    // 같은 값 재저장은 기록하지 않는다 - 갱신 책임은 ProfileManagementService 가 진다.
    @Column(name = "birth_time_changed_at")
    private Instant birthTimeChangedAt;

    public void softDelete() {
        this.isDeleted = true;
        this.deletedAt = Instant.now();
    }

    public void hide() {
        this.isHidden = true;
    }

    public void toggleHidden() {
        this.isHidden = !this.isHidden;
    }

    public void setRepresentative(boolean isRepresentative) {
        this.isRepresentative = isRepresentative;
    }

    /**
     * 본인 명식의 출생 입력 변경 시각을 기록한다(V198 호환 컬럼).
     *
     * 호출 규칙(서비스 계층 책임):
     * - is_self=true 인 명식에서 생년월일·시·분·성별·역법이 실제로 달라졌을 때만 호출한다.
     * - 실험실은 시간을 쓰지 않지만 소개팅 개인 스냅샷은 시·분을 쓰므로 시·분 변경도 기록한다.
     * - 같은 값 재저장 시에는 호출하지 않는다(불필요한 소개팅 재계산 방지).
     */
    public void markBirthTimeChanged(Instant changedAt) {
        this.birthTimeChangedAt = changedAt;
    }

    /**
     * 명식 정보를 수정한다.
     * 통변(interpretation_results)이 존재하지 않는 경우에만 호출 가능하다.
     * 통변 존재 여부 검증은 서비스 레이어에서 처리한다.
     */
    public void update(String name, LocalDate birthDate, int birthHour, int birthMinute,
                       Gender gender, CalendarType calendarType,
                       String relationshipKey, String customRelationshipLabel) {
        this.name = name;
        this.birthDate = birthDate;
        this.birthHour = birthHour;
        this.birthMinute = birthMinute;
        this.gender = gender;
        this.calendarType = calendarType;
        this.relationshipKey = relationshipKey;
        this.customRelationshipLabel = customRelationshipLabel;
    }

    /**
     * 구매한 1인 통변이 있어도 바꿀 수 있는 표시용 관계만 수정한다.
     * 계산 입력값과 이름은 건드리지 않아 기존 사주 결과/통변의 정합성을 유지한다.
     */
    public void updateRelationship(String relationshipKey, String customRelationshipLabel) {
        this.relationshipKey = relationshipKey;
        this.customRelationshipLabel = customRelationshipLabel;
    }
}
