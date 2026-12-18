package com.sajuinterpreter.profile.validation;

import com.sajuinterpreter.common.exception.BusinessException;
import com.sajuinterpreter.common.exception.CommonErrorCode;
import java.time.LocalDate;
import java.time.ZoneId;

/** 회원 등록과 비회원 원국 조회의 동일한 출생 입력 계약. */
public final class ProfileBirthInput {
    private ProfileBirthInput() { }

    public static void validateHour(int hour) {
        if (hour < -1 || hour > 23) {
            throw new BusinessException(CommonErrorCode.COMMON_001, "birthHour must be between -1 and 23");
        }
    }

    public static void validateDate(LocalDate date) {
        if (date == null || date.isBefore(LocalDate.of(1900, 1, 1))
                || date.isAfter(LocalDate.now(ZoneId.of("Asia/Seoul")))) {
            throw new BusinessException(CommonErrorCode.COMMON_001, "birthDate must be between 1900-01-01 and today");
        }
    }

    public static int resolveMinute(int hour, Integer minute) {
        if (hour == -1 || minute == null) return 0;
        if (minute < 0 || minute > 59) {
            throw new BusinessException(CommonErrorCode.COMMON_001, "birthMinute must be between 0 and 59");
        }
        return minute;
    }
}
