package com.seulgae.techblog.category.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * 카테고리와 카테고리별 글 수를 조회한다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see Category
 */
public interface CategoryRepository extends JpaRepository<Category, String> {

    /**
     * 모든 카테고리를 정렬 순서대로 조회한다.
     *
     * @return 카테고리 목록
     */
    List<Category> findAllByOrderBySortOrder();

    /**
     * 삭제되지 않은 글 수를 카테고리별로 센다.
     *
     * @return {카테고리 식별자, 글 수} 행 목록
     */
    @Query(value = "SELECT category_id, count(*) FROM tb_blog_post WHERE deleted_at IS NULL GROUP BY category_id",
            nativeQuery = true)
    List<Object[]> countLivePostsByCategory();
}
