package com.seulgae.techblog.admin.dto.response;

import com.seulgae.techblog.post.dto.response.PostSummaryResponseDTO;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * 관리자 대시보드의 글·회원·댓글 집계를 전달한다.
 *
 * @param totalPosts 삭제되지 않은 글 수
 * @param postsThisMonth 이번 달(Asia/Seoul)에 작성된 글 수
 * @param deletedPosts 삭제된 글 수
 * @param byCategory 카테고리별 글 수
 * @param recentPosts 최근 수정한 글 5개
 * @param membersByGrade 등급 값별 회원 수
 * @param membersByStatus 상태별 회원 수
 * @param pendingMembers 승인 대기 회원 수
 * @param recentComments 최근 댓글 5개
 * @author seulgae
 * @version 1.0, 관리자 도메인 도입
 * @see "None"
 */
public record DashboardResponseDTO(long totalPosts, long postsThisMonth, long deletedPosts, List<CategoryCountResponseDTO> byCategory, List<PostSummaryResponseDTO> recentPosts, Map<Integer, Long> membersByGrade, Map<String, Long> membersByStatus, long pendingMembers, List<AdminCommentResponseDTO> recentComments) {

    /**
     * DTO 생성에 사용할 새 빌더를 반환한다.
     *
     * @return 필드 값을 담을 빌더
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 필드 값을 모아 DashboardResponseDTO을(를) 생성한다.
     *
     * @author seulgae
     * @version 1.0, 관리자 도메인 도입
     * @see DashboardResponseDTO
     */
    @Setter
    @Accessors(fluent = true, chain = true)
    @NoArgsConstructor(access = AccessLevel.PRIVATE)
    public static final class Builder {

        private long totalPosts;
        private long postsThisMonth;
        private long deletedPosts;
        private List<CategoryCountResponseDTO> byCategory;
        private List<PostSummaryResponseDTO> recentPosts;
        private Map<Integer, Long> membersByGrade;
        private Map<String, Long> membersByStatus;
        private long pendingMembers;
        private List<AdminCommentResponseDTO> recentComments;

        /**
         * 수집한 값으로 DTO를 만든다.
         *
         * @return 생성된 DTO
         */
        public DashboardResponseDTO build() {
            return new DashboardResponseDTO(totalPosts, postsThisMonth, deletedPosts, byCategory, recentPosts, membersByGrade, membersByStatus, pendingMembers, recentComments);
        }
    }
}
