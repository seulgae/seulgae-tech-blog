package com.seulgae.techblog.admin.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 회원 등급 변경 요청 본문을 전달한다.
 *
 * @param grade 새 등급 값(1 일반, 2 운영자, 3 관리자)
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see "None"
 */
public record MemberGradeRequestDTO(@Min(1) @Max(3) int grade) {
}
