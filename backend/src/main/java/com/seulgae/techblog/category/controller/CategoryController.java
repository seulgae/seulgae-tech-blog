package com.seulgae.techblog.category.controller;

import com.seulgae.techblog.category.dto.response.CategoryResponseDTO;
import com.seulgae.techblog.category.service.CategoryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 카테고리 트리와 글 수를 JSON으로 제공하는 REST 컨트롤러이다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see CategoryService
 */
@RestController
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * 카테고리 서비스를 주입받는다.
     *
     * @param categoryService 카테고리 서비스
     */
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * 카테고리 그룹과 하위 카테고리별 글 수를 반환한다.
     *
     * @return 그룹별 카테고리 트리
     */
    @GetMapping("/api/categories")
    public List<CategoryResponseDTO> categories() {
        return categoryService.categories();
    }
}
