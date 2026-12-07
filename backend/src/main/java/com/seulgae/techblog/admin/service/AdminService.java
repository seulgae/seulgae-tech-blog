package com.seulgae.techblog.admin.service;

import com.seulgae.techblog.admin.dto.response.AdminCommentResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminMemberResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminPageResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminPostResponseDTO;
import com.seulgae.techblog.admin.dto.response.DashboardResponseDTO;
import com.seulgae.techblog.global.security.MemberPrincipal;
import java.util.List;

/**
 * 관리자 대시보드와 회원·글·댓글 관리 기능을 정의한다.
 *
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see "None"
 */
public interface AdminService {

    /**
     * 글·회원·댓글 집계를 모아 대시보드 정보를 만든다.
     *
     * @return 대시보드 정보
     */
    DashboardResponseDTO dashboard();

    /**
     * 회원 목록을 가입 최신순으로 조회한다.
     *
     * @param status 상태 필터(없으면 null 또는 빈 문자열)
     * @return 회원 목록
     */
    List<AdminMemberResponseDTO> listMembers(String status);

    /**
     * 회원 상태를 바꾼다. 승인 대기·거절에서 ACTIVE 로 바꾸면 승인 정보를 기록한다.
     *
     * @param id 회원 식별자
     * @param status 새 상태
     * @param actor 변경하는 관리자
     * @return 변경된 회원
     */
    AdminMemberResponseDTO changeStatus(long id, String status, MemberPrincipal actor);

    /**
     * 회원 등급을 바꾼다.
     *
     * @param id 회원 식별자
     * @param grade 새 등급 값(1~3)
     * @param actor 변경하는 관리자
     * @return 변경된 회원
     */
    AdminMemberResponseDTO changeGrade(long id, int grade, MemberPrincipal actor);

    /**
     * 글을 최신순으로 한 페이지 조회한다.
     *
     * @param includeDeleted 삭제된 글까지 포함하면 true
     * @param page 0부터 시작하는 쪽 번호
     * @param size 쪽 크기
     * @return 글 페이지
     */
    AdminPageResponseDTO<AdminPostResponseDTO> listPosts(boolean includeDeleted, int page, int size);

    /**
     * 삭제된 글을 되살린다.
     *
     * @param slug 글 주소
     * @return 되살린 글
     */
    AdminPostResponseDTO restorePost(String slug);

    /**
     * 글을 삭제 처리한다. 이미 삭제된 글이면 아무것도 하지 않는다.
     *
     * @param slug 글 주소
     */
    void deletePost(String slug);

    /**
     * 삭제되지 않은 댓글을 최신순으로 한 페이지 조회한다.
     *
     * @param page 0부터 시작하는 쪽 번호
     * @param size 쪽 크기
     * @return 댓글 페이지
     */
    AdminPageResponseDTO<AdminCommentResponseDTO> listComments(int page, int size);

    /**
     * 댓글을 삭제 처리한다.
     *
     * @param id 댓글 식별자
     */
    void deleteComment(long id);
}
