package com.sajuinterpreter.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sajuinterpreter.common.exception.ErrorCode;

/**
 * 모든 API 응답을 감싸는 공통 래퍼.
 *
 * 성공/실패 응답을 동일한 구조로 반환하여 프론트에서 일관되게 처리할 수 있다.
 *
 * 성공 응답 예:
 *   { "success": true, "data": { ... }, "error": null }
 *   -> @JsonInclude(NON_NULL) 적용으로 실제로는:
 *   { "success": true, "data": { ... } }
 *
 * 실패 응답 예:
 *   { "success": false, "error": { "code": "WALLET_001", "message": "Insufficient wallet balance",
 *     "messageKey": "errors.WALLET_001" } }
 *
 * 제네릭 타입 파라미터 명명 규칙:
 *   단일 문자(T, E, R) 금지. 의미를 알 수 있는 풀네임 사용.
 *
 * @param <ResponseBody> 성공 시 반환되는 데이터의 타입
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<ResponseBody>(
        boolean success,
        ResponseBody data,
        ErrorDetail error
) {

    // -- 성공 응답 --

    /**
     * 데이터를 포함하는 성공 응답.
     */
    public static <ResponseBody> ApiResponse<ResponseBody> success(ResponseBody data) {
        return new ApiResponse<>(true, data, null);
    }

    /**
     * 데이터 없는 성공 응답. (삭제, 상태 변경 등 반환값 불필요한 경우)
     */
    public static ApiResponse<Void> successEmpty() {
        return new ApiResponse<>(true, null, null);
    }

    // -- 실패 응답 --

    /**
     * ErrorCode 기반 실패 응답. 기본 메시지 사용.
     */
    public static ApiResponse<Void> error(ErrorCode errorCode) {
        return new ApiResponse<>(false, null, new ErrorDetail(
                errorCode.getCode(), errorCode.getMessage(), errorCode.getMessageKey()));
    }

    /**
     * ErrorCode 기반 실패 응답. 상세 메시지 지정.
     */
    public static ApiResponse<Void> error(ErrorCode errorCode, String detailMessage) {
        return new ApiResponse<>(false, null, new ErrorDetail(
                errorCode.getCode(), detailMessage, errorCode.getMessageKey()));
    }

    /**
     * 에러 상세 정보.
     *
     * @param code    에러 코드 (프론트가 이 값으로 분기)
     * @param message 개발자 디버깅용 메시지
     * @param messageKey 프론트 다국어 키
     */
    public record ErrorDetail(
            String code,
            String message,
            String messageKey
    ) {
    }
}
