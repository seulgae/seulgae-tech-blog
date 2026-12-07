package com.seulgae.techblog.category.service;

import com.seulgae.techblog.category.dto.response.CategoryResponseDTO;
import java.util.List;

/**
 * 카테고리 트리 조회 기능을 정의한다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see "None"
 */
public interface CategoryService {

    /**
     * 카테고리 그룹과 하위 카테고리별 글 수를 조회한다.
     *
     * @return 그룹별 카테고리 트리
     */
    List<CategoryResponseDTO> categories();
}
