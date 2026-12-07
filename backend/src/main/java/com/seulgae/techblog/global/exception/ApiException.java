package com.seulgae.techblog.global.exception;

import org.springframework.http.HttpStatus;

/**
 * HTTP 상태를 함께 담는 업무 예외이다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see ApiExceptionHandler
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    /**
     * 상태와 메시지로 예외를 만든다.
     *
     * @param status 응답에 쓸 HTTP 상태
     * @param message 응답 본문에 담을 메시지
     */
    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    /**
     * 응답에 쓸 HTTP 상태를 반환한다.
     *
     * @return HTTP 상태
     */
    public HttpStatus getStatus() {
        return status;
    }

    /**
     * 404 응답용 예외를 만든다.
     *
     * @param message 응답 메시지
     * @return 404 예외
     */
    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message);
    }

    /**
     * 409 응답용 예외를 만든다.
     *
     * @param message 응답 메시지
     * @return 409 예외
     */
    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }

    /**
     * 403 응답용 예외를 만든다.
     *
     * @param message 응답 메시지
     * @return 403 예외
     */
    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, message);
    }

    /**
     * 400 응답용 예외를 만든다.
     *
     * @param message 응답 메시지
     * @return 400 예외
     */
    public static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
}
