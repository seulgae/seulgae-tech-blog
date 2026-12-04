package com.seulgae.techblog.category;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** 카테고리 조회와 카테고리별 글 수. */
public interface CategoryRepository extends JpaRepository<Category, String> {

    List<Category> findAllByOrderBySortOrder();

    @Query(value = "SELECT category_id, count(*) FROM posts WHERE deleted_at IS NULL GROUP BY category_id",
            nativeQuery = true)
    List<Object[]> countLivePostsByCategory();
}
