package com.sajuinterpreter.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 특정 도메인에 속하지 않는 공통 에러 코드.
 *
 * 도메인 에러 코드(AuthErrorCode, ProfileErrorCode 등)로 분류할 수 없는
 * 범용적인 에러 상황에 사용한다.
 *
 * 코드 체계: COMMON_{3자리 번호}
 */
@Getter
@RequiredArgsConstructor
public enum CommonErrorCode implements ErrorCode {

    // -- 클라이언트 에러 --

    /** 요청 파라미터 검증 실패 (@Valid 등) */
    COMMON_001(400, "Invalid request parameters"),

    /** 인증이 필요한 API에 토큰 없이 접근 */
    COMMON_003(401, "Authentication required"),

    /** 인증은 됐지만 해당 리소스에 대한 권한 없음 */
    COMMON_004(403, "Access denied"),

    /** DB 제약 위반으로 인한 리소스 충돌 (unique / foreign key 위반) */
    COMMON_005(409, "Resource conflict"),

    /** 요청 본문/파라미터를 파싱하거나 바인딩할 수 없음 (깨진 JSON, 타입 불일치, 필수 파라미터 누락) */
    COMMON_006(400, "Malformed request"),

    /** SSE 등 한도 보호로 요청을 잠시 거절 */
    COMMON_007(429, "Too many requests"),

    /** 범용 리소스 없음 (도메인별 404 코드가 없는 ResponseStatusException 경로) */
    COMMON_008(404, "Resource not found"),

    // -- 서버 에러 --

    /** 예상하지 못한 서버 내부 오류. 로그 확인 필요. */
    COMMON_002(500, "Internal server error"),

    /** 서버가 살아 있는 채로 짧게 물러나 달라는 과부하/DB 연결 대기 응답. */
    COMMON_009(503, "Server is busy; retry automatically");

    private final int httpStatus;
    private final String message;

    @Override
    public String getCode() {
        return this.name();
    }
}
