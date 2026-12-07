package com.seulgae.techblog.member.dto.response;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 가입 완료 결과를 전달한다.
 *
 * @param username 가입한 아이디
 * @param status 가입 직후 회원 상태(PENDING)
 * @author seulgae
 * @version 1.0, 가입 응답을 Map 에서 DTO 로 교체
 * @see MemberResponseDTO
 */
public record SignupResponseDTO(String username, String status) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 SignupResponseDTO를 생성한다.
     *
     * @author seulgae
     * @version 1.0, 가입 응답을 Map 에서 DTO 로 교체
     * @see SignupResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private String username;
        private String status;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public SignupResponseDTO build() {
            return new SignupResponseDTO(username, status);
        }
    }
}
