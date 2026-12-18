package com.sajuinterpreter.profile.management;

import com.sajuinterpreter.profile.entity.CalendarType;
import com.sajuinterpreter.profile.entity.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 명식 등록/수정 요청 DTO.
 *
 * 등록(create)과 수정(update)이 대부분 동일한 필드를 사용한다.
 * isRepresentative(대표 명식)는 등록(create) 시에만 의미가 있다. true이면 기존 대표를 해제하고
 * 새 명식을 대표로 만든다. 수정(update) 경로에서는 이 값을 사용하지 않는다
 * (기존 명식의 대표 변경은 set-representative 경로로 이뤄진다).
 *
 * birthHour 유효 범위: -1 (시간 모름) 또는 0~23
 * DB CHECK 제약조건(chk_birth_hour)이 최종 방어선이며, 서비스에서도 검증한다.
 *
 * @param name         명식 이름 ("본인", "여자친구", "어머니" 등)
 * @param birthDate    생년월일
 * @param birthHour    태어난 시간 (-1: 모름, 0~23: 시)
 * @param gender       성별
 * @param calendarType 양력/음력/윤달
 * @param relationshipKey 관계 프리셋 key(ProfileRelationshipKeyCatalog). 기타/미선택이면 null.
 * @param customRelationshipLabel 기타(직접입력) 관계 라벨. 프리셋에 없는 관계를 직접 적었을 때만. 아니면 null.
 * @param isRepresentative 대표 명식 여부. 등록 시에만 사용하며 본인 여부와는 별개다.
 */
public record ProfileManagementRequest(

        @NotBlank(message = "name is required")
        @Size(max = 50, message = "name must be 50 characters or less")
        String name,

        @NotNull(message = "birthDate is required")
        LocalDate birthDate,

        @NotNull(message = "birthHour is required")
        @Min(-1) @Max(23) Integer birthHour,

        // 출생 분(0~59). null 이면 0(정시) - 분 입력이 없는 기존 클라이언트와 호환.
        // 시간 모름(birthHour = -1)이면 서비스가 0 으로 강제한다. V89 에서 저장 컬럼으로 승격.
        Integer birthMinute,

        @NotNull(message = "gender is required")
        Gender gender,

        @NotNull(message = "calendarType is required")
        CalendarType calendarType,

        // 관계 프리셋 key(V162 key 체계). 손님이 관계 선택지에서 고른 항목의 key.
        // 유효 값은 ProfileRelationshipKeyCatalog 가 검증한다(모르는 값은 PROFILE_008).
        // 기타(직접입력)이거나 아직 안 골랐으면 null. 관계는 선택 항목이라 @NotNull 을 걸지 않는다.
        @Size(max = 30, message = "relationshipKey must be 30 characters or less")
        String relationshipKey,

        // 기타(직접입력) 관계 라벨. relationshipKey 대신 이 값이 오면 서비스가 "기타"로 처리한다.
        @Size(max = 50, message = "customRelationshipLabel must be 50 characters or less")
        String customRelationshipLabel,

        // 대표(기본 표시) 명식으로 지정할지 여부. true 면 이 명식을 대표로 만든다(기존 대표는 해제; 이동 가능).
        // 본인(isSelf=true)으로 등록하면 대표도 자동으로 함께 지정된다. 원시 boolean 이라 미전송 시 false.
        boolean isRepresentative,

        // 본인 명식으로 등록할지 여부(V142, 대표와 분리). true 면 이 명식을 본인으로 고정한다.
        // 유저당 본인은 최대 1개다(이미 있으면 PROFILE_004 로 거부). 본인 등록 시 대표도 함께 지정된다.
        // 오늘의 운세·소개팅이 본인 명식을 기준으로 한다. 등록(create) 시에만 사용한다.
        boolean isSelf
) {
}
