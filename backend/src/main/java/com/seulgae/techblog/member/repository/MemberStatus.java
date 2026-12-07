package com.seulgae.techblog.member.repository;

/**
 * 회원 상태이다. ACTIVE 인 회원만 로그인한다.
 *
 * @author seulgae
 * @version 1.0, 회원 상태 도입
 * @see Member
 */
public enum MemberStatus {
    PENDING, ACTIVE, REJECTED, SUSPENDED
}
