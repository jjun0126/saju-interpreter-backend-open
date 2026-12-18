package com.sajuinterpreter.common.exception;

import lombok.Getter;

/**
 * 비즈니스 로직에서 발생하는 예외를 통일된 형식으로 전달하는 래퍼.
 *
 * Service 계층에서 비정상 상황 감지 시 이 예외를 던진다.
 * GlobalExceptionHandler가 이를 잡아서 ApiResponse.error() 형태로 변환한다.
 *
 * 사용 예:
 *   throw new BusinessException(WalletErrorCode.WALLET_001);
 *   throw new BusinessException(ProfileErrorCode.PROFILE_002, "소유자가 아닌 명식입니다. profileId=42");
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    /**
     * 에러 코드만으로 생성.
     * 메시지는 ErrorCode의 기본 메시지를 사용한다.
     */
    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

    /**
     * 에러 코드 + 상세 메시지로 생성.
     * 기본 메시지 대신 상황에 맞는 구체적인 메시지를 전달할 때 사용한다.
     * 이 메시지가 API 응답의 error.message에 들어간다.
     */
    public BusinessException(ErrorCode errorCode, String detailMessage) {
        super(detailMessage);
        this.errorCode = errorCode;
    }

    /**
     * 에러 코드 + 원인 예외로 생성.
     * 외부 연동/암호화 등에서 잡은 예외를 비즈니스 예외로 감쌀 때 사용한다.
     * 원인(cause)을 체인에 보존해야 운영 로그에서 근본 원인을 추적할 수 있다.
     */
    public BusinessException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.errorCode = errorCode;
    }

    /**
     * 에러 코드 + 상세 메시지 + 원인 예외로 생성.
     * 상황별 메시지를 남기면서 원인 체인도 함께 보존한다.
     */
    public BusinessException(ErrorCode errorCode, String detailMessage, Throwable cause) {
        super(detailMessage, cause);
        this.errorCode = errorCode;
    }
}
