package com.seulgae.techblog.admin.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * 회원 상태 변경 요청 본문을 전달한다.
 *
 * @param status 새 상태(PENDING/ACTIVE/REJECTED/SUSPENDED)
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see "None"
 */
public record MemberStatusRequestDTO(@NotBlank String status) {
}
