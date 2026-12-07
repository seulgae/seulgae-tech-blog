package com.seulgae.techblog.comment.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;

/**
 * 글 댓글 엔티티이며 삭제는 deletedAt 만 채우는 소프트 삭제이다.
 *
 * @author seulgae
 * @version 1.0, 댓글 엔티티 도입
 * @see CommentRepository
 */
@Entity
@Table(name = "tb_blog_comment")
public class Comment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "post_id", nullable = false, updatable = false)
    private Long postId;

    @Column(name = "parent_id", updatable = false)
    private Long parentId;

    @Column(name = "author_id", nullable = false, updatable = false)
    private Long authorId;

    @Column(nullable = false, columnDefinition = "text")
    private String body;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    /** JPA 가 사용하는 기본 생성자이다. */
    protected Comment() {
    }

    /**
     * 새 댓글을 만든다. 수정 시각은 작성 시각과 같게 시작한다.
     *
     * @param postId 글 식별자
     * @param parentId 부모 댓글 식별자(최상위 댓글이면 null)
     * @param authorId 작성자 회원 식별자
     * @param body 본문
     * @param createdAt 작성 시각
     */
    public Comment(Long postId, Long parentId, Long authorId, String body, OffsetDateTime createdAt) {
        this.postId = postId;
        this.parentId = parentId;
        this.authorId = authorId;
        this.body = body;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    /**
     * 본문을 바꾸고 수정 시각을 갱신한다.
     *
     * @param body 새 본문
     * @param now 수정 시각
     */
    public void edit(String body, OffsetDateTime now) {
        this.body = body;
        this.updatedAt = now;
    }

    /**
     * 댓글을 삭제 처리한다.
     *
     * @param now 삭제 시각
     */
    public void markDeleted(OffsetDateTime now) {
        this.deletedAt = now;
    }

    /** @return 댓글 식별자 */
    public Long getId() { return id; }

    /** @return 글 식별자 */
    public Long getPostId() { return postId; }

    /** @return 부모 댓글 식별자(최상위 댓글이면 null) */
    public Long getParentId() { return parentId; }

    /** @return 작성자 회원 식별자 */
    public Long getAuthorId() { return authorId; }

    /** @return 본문 */
    public String getBody() { return body; }

    /** @return 작성 시각 */
    public OffsetDateTime getCreatedAt() { return createdAt; }

    /** @return 수정 시각 */
    public OffsetDateTime getUpdatedAt() { return updatedAt; }

    /** @return 삭제 시각(삭제되지 않았으면 null) */
    public OffsetDateTime getDeletedAt() { return deletedAt; }

    /** @return 삭제된 댓글이면 true */
    public boolean isDeleted() { return deletedAt != null; }
}
