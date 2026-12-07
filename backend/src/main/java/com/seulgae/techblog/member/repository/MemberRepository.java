package com.seulgae.techblog.member.repository;

import java.util.List;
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

    /**
     * 등급별 회원 수를 센다.
     *
     * @param grade 등급
     * @return 회원 수
     */
    long countByGrade(MemberGrade grade);

    /**
     * 상태별 회원 수를 센다.
     *
     * @param status 상태
     * @return 회원 수
     */
    long countByStatus(MemberStatus status);

    /**
     * 등급과 상태가 모두 일치하는 회원 수를 센다.
     *
     * @param grade 등급
     * @param status 상태
     * @return 회원 수
     */
    long countByGradeAndStatus(MemberGrade grade, MemberStatus status);

    /**
     * 모든 회원을 가입 최신순으로 조회한다(관리자용).
     *
     * @return 회원 목록
     */
    List<Member> findAllByOrderByCreatedAtDescIdDesc();

    /**
     * 상태가 일치하는 회원을 가입 최신순으로 조회한다(관리자용).
     *
     * @param status 상태
     * @return 회원 목록
     */
    List<Member> findByStatusOrderByCreatedAtDescIdDesc(MemberStatus status);

    /**
     * 등급과 상태가 일치하는 회원 중 id 가 가장 작은 회원을 찾는다.
     *
     * @param grade 등급
     * @param status 상태
     * @return 회원(없으면 비어 있음)
     */
    Optional<Member> findFirstByGradeAndStatusOrderByIdAsc(MemberGrade grade, MemberStatus status);
}
