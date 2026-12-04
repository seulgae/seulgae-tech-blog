package com.seulgae.techblog.post;

import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** 글 조회. 목록·이전/다음 글은 삭제된 글을 뺍니다. */
public interface PostRepository extends JpaRepository<Post, Long> {

    Optional<Post> findBySlug(String slug);

    boolean existsBySlug(String slug);

    String FILTER = """
            FROM posts p
            WHERE p.deleted_at IS NULL
              AND (CAST(:category AS text) IS NULL OR p.category_id = :category)
              AND (CAST(:tag AS text) IS NULL OR :tag = ANY(p.tags))
              AND (CAST(:q AS text) IS NULL
                   OR p.title ILIKE '%' || :q || '%'
                   OR p.summary ILIKE '%' || :q || '%'
                   OR p.body_md ILIKE '%' || :q || '%')
            """;

    @Query(value = "SELECT p.* " + FILTER + " ORDER BY p.created_at DESC, p.id DESC",
            countQuery = "SELECT count(*) " + FILTER,
            nativeQuery = true)
    Page<Post> search(@Param("category") String category, @Param("tag") String tag,
                      @Param("q") String q, Pageable pageable);

    /** 바로 이전(더 오래된) 글. */
    @Query(value = """
            SELECT * FROM posts WHERE deleted_at IS NULL
              AND (created_at, id) < (:createdAt, :id)
            ORDER BY created_at DESC, id DESC LIMIT 1
            """, nativeQuery = true)
    Optional<Post> findOlder(@Param("createdAt") OffsetDateTime createdAt, @Param("id") Long id);

    /** 바로 다음(더 최신) 글. */
    @Query(value = """
            SELECT * FROM posts WHERE deleted_at IS NULL
              AND (created_at, id) > (:createdAt, :id)
            ORDER BY created_at ASC, id ASC LIMIT 1
            """, nativeQuery = true)
    Optional<Post> findNewer(@Param("createdAt") OffsetDateTime createdAt, @Param("id") Long id);
}
