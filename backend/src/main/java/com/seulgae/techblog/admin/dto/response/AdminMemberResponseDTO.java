package com.seulgae.techblog.admin.dto.response;

import java.time.OffsetDateTime;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 관리자 화면의 회원 한 명을 전달한다.
 *
 * @param id 회원 식별자
 * @param username 아이디
 * @param name 이름
 * @param email 이메일
 * @param grade 등급 값(1 일반, 2 운영자, 3 관리자)
 * @param status 상태(PENDING/ACTIVE/REJECTED/SUSPENDED)
 * @param signupSource 가입 경로
 * @param createdAt 가입 시각
 * @param approvedAt 승인 시각(승인 전이면 null)
 * @param approvedBy 승인한 관리자 식별자(없으면 null)
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see "None"
 */
public record AdminMemberResponseDTO(long id, String username, String name, String email, int grade, String status, String signupSource, OffsetDateTime createdAt, OffsetDateTime approvedAt, Long approvedBy) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 AdminMemberResponseDTO을(를) 생성한다.
     *
     * @author seulgae
     * @version 1.0, 관리자 도메인 도입
     * @see AdminMemberResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private long id;
        private String username;
        private String name;
        private String email;
        private int grade;
        private String status;
        private String signupSource;
        private OffsetDateTime createdAt;
        private OffsetDateTime approvedAt;
        private Long approvedBy;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public AdminMemberResponseDTO build() {
            return new AdminMemberResponseDTO(id, username, name, email, grade, status, signupSource, createdAt, approvedAt, approvedBy);
        }
    }
}
