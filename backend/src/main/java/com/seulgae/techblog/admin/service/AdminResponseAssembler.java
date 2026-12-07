package com.seulgae.techblog.admin.service;

import com.seulgae.techblog.admin.dto.response.AdminCommentResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminMemberResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminPageResponseDTO;
import com.seulgae.techblog.admin.dto.response.AdminPostResponseDTO;
import com.seulgae.techblog.admin.dto.response.CategoryCountResponseDTO;
import com.seulgae.techblog.admin.dto.response.DashboardResponseDTO;
import com.seulgae.techblog.comment.repository.Comment;
import com.seulgae.techblog.member.repository.Member;
import com.seulgae.techblog.post.dto.response.PostSummaryResponseDTO;
import com.seulgae.techblog.post.repository.Post;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;

/**
 * 관리자 화면용 엔티티를 HTTP 응답 DTO로 조립한다.
 *
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see AdminService
 */
public final class AdminResponseAssembler {

    private AdminResponseAssembler() {
    }

    /**
     * 회원을 관리자용 DTO로 바꾼다.
     *
     * @param member 회원 엔티티
     * @return 회원 DTO
     */
    public static AdminMemberResponseDTO toMember(Member member) {
        return AdminMemberResponseDTO.builder()
                .id(member.getId())
                .username(member.getUsername())
                .name(member.getName())
                .email(member.getEmail())
                .grade(member.getGrade().code())
                .status(member.getStatus().name())
                .signupSource(member.getSignupSource())
                .createdAt(member.getCreatedAt())
                .approvedAt(member.getApprovedAt())
                .approvedBy(member.getApprovedBy())
                .build();
    }

    /**
     * 글을 관리자용 DTO로 바꾼다.
     *
     * @param post 글 엔티티
     * @param authorName 작성자 이름(없으면 빈 문자열)
     * @return 글 DTO
     */
    public static AdminPostResponseDTO toPost(Post post, String authorName) {
        return AdminPostResponseDTO.builder()
                .slug(post.getSlug())
                .title(post.getTitle())
                .categoryId(post.getCategoryId())
                .authorName(authorName)
                .createdAt(post.getCreatedAt())
                .updatedAt(post.getUpdatedAt())
                .deleted(post.isDeleted())
                .deletedAt(post.getDeletedAt())
                .build();
    }

    /**
     * 댓글을 글 정보가 붙은 관리자용 DTO로 바꾼다.
     *
     * @param comment 댓글 엔티티
     * @param authorName 작성자 이름
     * @param post 댓글이 달린 글(찾지 못하면 null)
     * @return 댓글 DTO
     */
    public static AdminCommentResponseDTO toComment(Comment comment, String authorName, Post post) {
        return AdminCommentResponseDTO.builder()
                .id(comment.getId())
                .parentId(comment.getParentId())
                .authorName(authorName)
                .body(comment.getBody())
                .postSlug(post == null ? "" : post.getSlug())
                .postTitle(post == null ? "" : post.getTitle())
                .createdAt(comment.getCreatedAt())
                .build();
    }

    /**
     * 변환한 항목과 페이지 정보를 목록 응답 DTO로 조립한다.
     *
     * @param items 변환한 항목 목록
     * @param source 조회한 페이지
     * @param <T> 항목 형식
     * @return 목록 응답 DTO
     */
    public static <T> AdminPageResponseDTO<T> toPage(List<T> items, Page<?> source) {
        return AdminPageResponseDTO.<T>builder()
                .items(items)
                .page(source.getNumber())
                .size(source.getSize())
                .total(source.getTotalElements())
                .build();
    }

    /**
     * 카테고리별 글 수 DTO를 만든다.
     *
     * @param categoryId 카테고리 식별자
     * @param label 카테고리 표시 이름
     * @param count 글 수
     * @return 카테고리별 글 수 DTO
     */
    public static CategoryCountResponseDTO toCategoryCount(String categoryId, String label, long count) {
        return CategoryCountResponseDTO.builder().categoryId(categoryId).label(label).count(count).build();
    }

    /**
     * 집계 값을 대시보드 DTO로 조립한다.
     *
     * @param totalPosts 삭제되지 않은 글 수
     * @param postsThisMonth 이번 달 글 수
     * @param deletedPosts 삭제된 글 수
     * @param byCategory 카테고리별 글 수
     * @param recentPosts 최근 수정한 글
     * @param membersByGrade 등급 값별 회원 수
     * @param membersByStatus 상태별 회원 수
     * @param recentComments 최근 댓글
     * @return 대시보드 DTO
     */
    public static DashboardResponseDTO toDashboard(long totalPosts, long postsThisMonth, long deletedPosts,
                                                   List<CategoryCountResponseDTO> byCategory,
                                                   List<PostSummaryResponseDTO> recentPosts,
                                                   Map<Integer, Long> membersByGrade,
                                                   Map<String, Long> membersByStatus,
                                                   List<AdminCommentResponseDTO> recentComments) {
        return DashboardResponseDTO.builder()
                .totalPosts(totalPosts)
                .postsThisMonth(postsThisMonth)
                .deletedPosts(deletedPosts)
                .byCategory(byCategory)
                .recentPosts(recentPosts)
                .membersByGrade(membersByGrade)
                .membersByStatus(membersByStatus)
                .pendingMembers(membersByStatus.getOrDefault("PENDING", 0L))
                .recentComments(recentComments)
                .build();
    }
}
