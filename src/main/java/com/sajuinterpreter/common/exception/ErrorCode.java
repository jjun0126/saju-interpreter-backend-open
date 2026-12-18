package com.sajuinterpreter.common.exception;

/**
 * 모든 도메인 에러 코드가 구현하는 공통 인터페이스.
 *
 * 도메인별로 Enum을 만들고 이 인터페이스를 구현한다.
 * 예: AuthErrorCode, ProfileErrorCode, WalletErrorCode, InterpretationErrorCode
 *
 * 프론트는 code/messageKey로 사용자 문구를 고르고 message는 진단에만 쓴다.
 */
public interface ErrorCode {

    /**
     * 에러 코드 문자열.
     * 형식: "{도메인}_{번호}" (예: "AUTH_001", "WALLET_001", "COMMON_002")
     */
    String getCode();

    /**
     * HTTP 상태 코드.
     * 예: 400, 401, 403, 404, 409, 500
     */
    int getHttpStatus();

    /**
     * 개발자용 에러 메시지 (영문).
     * 응답에는 포함되지만 화면 표시용이 아닌 진단용이다.
     */
    String getMessage();

    /** 모든 앱이 공유하는 다국어 키. 개별 enum이 다시 문자열을 만들지 않는다. */
    default String getMessageKey() {
        return "errors." + getCode();
    }
}
