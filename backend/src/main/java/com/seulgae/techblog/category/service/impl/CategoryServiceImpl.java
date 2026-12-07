package com.seulgae.techblog.category.service.impl;

import com.seulgae.techblog.category.dto.response.CategoryResponseDTO;
import com.seulgae.techblog.category.repository.CategoryRepository;
import com.seulgae.techblog.category.service.CategoryResponseAssembler;
import com.seulgae.techblog.category.service.CategoryService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 카테고리 트리와 글 수를 조회한다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see CategoryService
 */
@Service
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    /**
     * 카테고리 저장소를 주입받는다.
     *
     * @param categoryRepository 카테고리 저장소
     */
    public CategoryServiceImpl(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    /** {@inheritDoc} */
    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponseDTO> categories() {
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : categoryRepository.countLivePostsByCategory()) {
            counts.put((String) row[0], ((Number) row[1]).longValue());
        }
        return CategoryResponseAssembler.toTree(categoryRepository.findAllByOrderBySortOrder(), counts);
    }
}
