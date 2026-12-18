package com.sajuinterpreter.profile.management;

import com.sajuinterpreter.profile.entity.CalendarType;
import com.sajuinterpreter.profile.entity.Gender;

import java.time.Instant;
import java.time.LocalDate;

/**
 * 명식 조회/등록/수정 응답 DTO.
 *
 * 내부 운영 필드(isDeleted, deletedAt, userId)는 포함하지 않는다.
 * hasInterpretation: 통변 존재 여부. 프론트에서 수정/삭제 버튼 활성화 판단에 사용.
 *
 * @param sajuProfileId   명식 ID
 * @param name            명식 이름
 * @param birthDate       생년월일
 * @param birthHour       태어난 시간 (-1: 모름)
 * @param gender          성별
 * @param calendarType    양력/음력/윤달
 * @param isRepresentative 대표 명식 여부
 * @param isHidden        숨김 여부
 * @param relationshipKey 관계 프리셋 key(V162). 기타(직접입력)이거나 미선택이면 null.
 * @param customRelationshipLabel 기타(직접입력) 관계 라벨. 프리셋 선택/미선택이면 null.
 * @param relationshipLabel 표시용 관계 라벨(서버 확정). 직접입력이면 그 텍스트, 프리셋이면 카탈로그 라벨, 미선택이면 null.
 * @param hasInterpretation 통변 결과 존재 여부 (수정/삭제 가능 여부 판단용)
 * @param createdAt       생성 시간
 */
public record ProfileManagementResponse(
        Long sajuProfileId,
        String name,
        LocalDate birthDate,
        int birthHour,
        // 출생 분(0~59). 시간 모름(birthHour = -1)이면 항상 0.
        int birthMinute,
        Gender gender,
        CalendarType calendarType,
        boolean isRepresentative,
        // 본인 명식 여부(V142, 대표와 분리). 프론트가 본인 등록 여부·잠금 UI 판단에 쓴다.
        boolean isSelf,
        boolean isHidden,
        // 관계 프리셋 key 와 기타(직접입력) 라벨. 수정 화면 프리필에 둘 다 필요하다
        // (custom 이 있으면 화면이 "기타 + 직접입력"으로 복원한다).
        String relationshipKey,
        String customRelationshipLabel,
        // 표시용 관계 라벨(서버 확정). 화면은 key -> label 매핑을 중복 보유하지 않고 이 값을 그대로 쓴다.
        String relationshipLabel,
        boolean hasInterpretation,
        Instant createdAt
) {
}
