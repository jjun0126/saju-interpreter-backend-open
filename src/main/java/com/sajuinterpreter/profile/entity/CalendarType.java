package com.sajuinterpreter.profile.entity;

/**
 * 달력 타입.
 * saju-calculator API 변환 규칙:
 * - SOLAR -> calendarType="solar", selectedLeapMonth=false
 * - LUNAR -> calendarType="lunar", selectedLeapMonth=false
 * - LUNAR_LEAP -> calendarType="lunar", selectedLeapMonth=true
 */
public enum CalendarType {
    SOLAR,
    LUNAR,
    LUNAR_LEAP
}
