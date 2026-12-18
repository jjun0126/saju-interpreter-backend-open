package com.sajuinterpreter.profile;

import com.sajuinterpreter.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 명식(사주 프로필) 도메인 에러 코드.
 *
 * PROFILE_001: 명식을 찾을 수 없음 (삭제됨 또는 존재하지 않음)
 * PROFILE_002: 본인의 명식이 아님 (소유권 검증 실패)
 * PROFILE_003: 통변이 존재하여 수정/삭제 불가 (숨김만 가능)
 * PROFILE_004: 본인 명식은 유저당 하나만 등록 가능 (이미 있는데 또 등록 시도)
 * PROFILE_005: 본인 명식의 이름/생년월일/성별/역법은 수정 불가 (시간만 수정 가능; 변경은 관리자 해제 경로)
 * PROFILE_006: 본인 명식은 삭제 불가 (삭제 후 재등록으로 계정당 1개 우회 방지; 변경은 관리자 경로)
 * PROFILE_007: 현재 대표 명식은 바로 숨김/삭제 불가 (먼저 다른 명식을 대표로 변경해야 함)
 * PROFILE_009: 같은 출생 정보의 활성 명식이 이미 등록됨
 */
@Getter
@RequiredArgsConstructor
public enum ProfileErrorCode implements ErrorCode {

    // 명식을 찾을 수 없음
    PROFILE_001(404, "PROFILE_001", "Saju profile not found"),

    // 본인의 명식이 아님 (다른 유저의 명식에 접근 시도)
    PROFILE_002(403, "PROFILE_002", "Not the owner of this profile"),

    // 통변 결과가 존재하여 수정/삭제 불가
    // 명식 변경 시 기존 통변과 데이터 불일치가 발생하므로 거부
    // 숨김(toggle-hidden)은 허용
    PROFILE_003(409, "PROFILE_003", "Cannot modify or delete profile with existing interpretations"),

    // 본인 사주는 유저당 하나만 등록할 수 있음.
    // 이미 본인 명식이 있는데 또 본인 사주로 등록을 시도하면 거부한다.
    // (본인은 한 번만 등록 가능; 이후 변경/해제는 관리자 경로로만 이뤄진다.)
    PROFILE_004(409, "PROFILE_004", "Self profile already exists"),

    // 본인 명식의 이름/생년월일/성별/역법은 잠긴다. 시간(birthHour/birthMinute)만 수정할 수 있다.
    // 자기신고 생년월일을 매치마다 유리하게 바꾸는 게이밍 방지가 목적. 정정은 관리자 해제 경로.
    PROFILE_005(409, "PROFILE_005", "Only the birth time of the self profile can be changed"),

    // 본인 명식은 삭제할 수 없다. 통변 없는 본인을 삭제하고 다시 등록하면 계정당 1개 잠금이
    // 무력화되므로 막는다. 본인 정보 정정이 필요하면 관리자 경로를 쓴다.
    PROFILE_006(409, "PROFILE_006", "Self profile cannot be deleted"),

    // 대표 명식은 자유롭게 교체할 수 있지만 현재 대표를 바로 숨기거나 삭제할 수는 없다.
    // 먼저 다른 명식을 대표로 선택하면 기존 대표의 숨김/삭제가 가능해진다.
    PROFILE_007(409, "PROFILE_007", "Change the representative profile before hiding or deleting the current one"),

    // 관계 key 가 카탈로그(ProfileRelationshipKeyCatalog)에 없는 값. 프리셋에 없는 관계는
    // customRelationshipLabel(기타 직접입력)로 보내야 한다. self key 를 본인이 아닌 명식에
    // 저장하려는 경우도 이 코드로 거부한다(V162 key 체계 전환).
    PROFILE_008(400, "PROFILE_008", "Invalid relationship key"),

    // 이름이나 관계만 바꿔 같은 사람의 명식을 여러 번 만드는 우회를 막는다.
    // 동일성은 사주 계산 입력값(생년월일/시/분/성별/역법)으로 판단한다.
    PROFILE_009(409, "PROFILE_009", "Saju profile with the same birth information already exists"),

    PROFILE_010(403, "PROFILE_010", "Self profile must reach age 19 in the current calendar year");

    private final int httpStatus;
    private final String code;
    private final String message;
}
