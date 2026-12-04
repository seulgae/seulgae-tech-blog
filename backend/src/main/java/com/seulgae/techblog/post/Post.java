package com.seulgae.techblog.post;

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
 * 블로그 글입니다. 삭제는 deletedAt 만 채웁니다.
 * @author seulgae
 * @version 1.0, 글 저장·소프트 삭제
 */
@Entity
@Table(name = "posts")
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

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    protected Post() {
    }

    public Post(String slug, String title, String summary, String bodyMd, String categoryId,
                String[] tags, OffsetDateTime createdAt) {
        this.slug = slug;
        this.title = title;
        this.summary = summary;
        this.bodyMd = bodyMd;
        this.categoryId = categoryId;
        this.tags = tags;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public void update(String title, String summary, String bodyMd, String categoryId, String[] tags, OffsetDateTime now) {
        this.title = title;
        this.summary = summary;
        this.bodyMd = bodyMd;
        this.categoryId = categoryId;
        this.tags = tags;
        this.updatedAt = now;
    }

    public void markDeleted(OffsetDateTime now) {
        this.deletedAt = now;
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public String getBodyMd() { return bodyMd; }
    public String getCategoryId() { return categoryId; }
    public String[] getTags() { return tags; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public OffsetDateTime getDeletedAt() { return deletedAt; }
    public boolean isDeleted() { return deletedAt != null; }
}
