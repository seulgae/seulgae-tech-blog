package com.seulgae.techblog.member.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 회원을 조회·저장한다.
 *
 * @author seulgae
 * @version 1.0, 회원 저장소 도입
 * @see Member
 */
public interface MemberRepository extends JpaRepository<Member, Long> {

    /**
     * 아이디로 회원을 찾는다.
     *
     * @param username 아이디
     * @return 회원
     */
    Optional<Member> findByUsername(String username);

    /**
     * 아이디가 이미 있는지 확인한다.
     *
     * @param username 아이디
     * @return 있으면 true
     */
    boolean existsByUsername(String username);

    /**
     * 대소문자 구분 없이 이메일이 이미 있는지 확인한다.
     *
     * @param email 이메일
     * @return 있으면 true
     */
    boolean existsByEmailIgnoreCase(String email);
}
