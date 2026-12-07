package com.seulgae.techblog.post.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * 블로그 글 엔티티이며 삭제는 deletedAt 만 채우는 소프트 삭제이다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see PostRepository
 */
@Entity
@Table(name = "tb_blog_post")
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120, updatable = false)
    private String slug;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(name = "body_md", nullable = false, columnDefinition = "text")
    private String bodyMd;

    @Column(name = "category_id", nullable = false, length = 40)
    private String categoryId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, columnDefinition = "text[]")
    private String[] tags;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "author_id", updatable = false)
    private Long authorId;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    /** JPA 가 사용하는 기본 생성자이다. */
    protected Post() {
    }

    /**
     * 새 글을 만든다. 수정 시각은 작성 시각과 같게 시작한다.
     *
     * @param slug 글 주소
     * @param title 제목
     * @param summary 요약
     * @param bodyMd 마크다운 본문
     * @param categoryId 카테고리 식별자
     * @param tags 태그 목록
     * @param createdAt 작성 시각
     */
    public Post(String slug, String title, String summary, String bodyMd, String categoryId,
                String[] tags, OffsetDateTime createdAt) {
        this(slug, title, summary, bodyMd, categoryId, tags, createdAt, null);
    }

    /**
     * 작성자가 있는 새 글을 만든다. 수정 시각은 작성 시각과 같게 시작한다.
     *
     * @param slug 글 주소
     * @param title 제목
     * @param summary 요약
     * @param bodyMd 마크다운 본문
     * @param categoryId 카테고리 식별자
     * @param tags 태그 목록
     * @param createdAt 작성 시각
     * @param authorId 작성자 회원 식별자(없으면 null)
     */
    public Post(String slug, String title, String summary, String bodyMd, String categoryId,
                String[] tags, OffsetDateTime createdAt, Long authorId) {
        this.authorId = authorId;
        this.slug = slug;
        this.title = title;
        this.summary = summary;
        this.bodyMd = bodyMd;
        this.categoryId = categoryId;
        this.tags = tags;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    /**
     * 글 내용을 바꾸고 수정 시각을 갱신한다.
     *
     * @param title 제목
     * @param summary 요약
     * @param bodyMd 마크다운 본문
     * @param categoryId 카테고리 식별자
     * @param tags 태그 목록
     * @param now 수정 시각
     */
    public void update(String title, String summary, String bodyMd, String categoryId, String[] tags, OffsetDateTime now) {
        this.title = title;
        this.summary = summary;
        this.bodyMd = bodyMd;
        this.categoryId = categoryId;
        this.tags = tags;
        this.updatedAt = now;
    }

    /**
     * 글을 삭제 처리한다.
     *
     * @param now 삭제 시각
     */
    public void markDeleted(OffsetDateTime now) {
        this.deletedAt = now;
    }

    /** 삭제 처리한 글을 되살린다. */
    public void restore() {
        this.deletedAt = null;
    }

    /** @return 글 식별자 */
    public Long getId() { return id; }

    /** @return 글 주소 */
    public String getSlug() { return slug; }

    /** @return 제목 */
    public String getTitle() { return title; }

    /** @return 요약 */
    public String getSummary() { return summary; }

    /** @return 마크다운 본문 */
    public String getBodyMd() { return bodyMd; }

    /** @return 카테고리 식별자 */
    public String getCategoryId() { return categoryId; }

    /** @return 태그 목록 */
    public String[] getTags() { return tags; }

    /** @return 작성 시각 */
    public OffsetDateTime getCreatedAt() { return createdAt; }

    /** @return 수정 시각 */
    public OffsetDateTime getUpdatedAt() { return updatedAt; }

    /** @return 작성자 회원 식별자(없으면 null) */
    public Long getAuthorId() { return authorId; }

    /** @return 삭제 시각(삭제되지 않았으면 null) */
    public OffsetDateTime getDeletedAt() { return deletedAt; }

    /** @return 삭제된 글이면 true */
    public boolean isDeleted() { return deletedAt != null; }
}
