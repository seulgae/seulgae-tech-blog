package com.seulgae.techblog.global.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 예외를 {"message": "..."} 응답으로 바꾼다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see ApiException
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    /**
     * 업무 예외를 상태 코드와 메시지 응답으로 바꾼다.
     *
     * @param e 업무 예외
     * @return 예외의 상태와 메시지를 담은 응답
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> handle(ApiException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("message", e.getMessage()));
    }

    /**
     * 입력 검증 실패를 400 응답으로 바꾼다.
     *
     * @param e 검증 실패 예외
     * @return 첫 번째 검증 오류 메시지를 담은 400 응답
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .findFirst().orElse("입력값을 확인하세요.");
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", message));
    }
}
