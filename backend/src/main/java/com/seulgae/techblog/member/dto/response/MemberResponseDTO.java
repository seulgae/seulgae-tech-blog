package com.seulgae.techblog.member.dto.response;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 로그인한 회원 정보를 전달한다.
 *
 * @param id 회원 식별자
 * @param username 아이디
 * @param name 이름
 * @param grade 등급(1 일반, 2 운영자, 3 관리자)
 * @author seulgae
 * @version 1.0, 회원 응답 도입
 * @see "None"
 */
public record MemberResponseDTO(long id, String username, String name, int grade) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 MemberResponseDTO를 생성한다.
     *
     * @author seulgae
     * @version 1.0, 회원 응답 도입
     * @see MemberResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private long id;
        private String username;
        private String name;
        private int grade;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public MemberResponseDTO build() {
            return new MemberResponseDTO(id, username, name, grade);
        }
    }
}
