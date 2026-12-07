package com.seulgae.techblog.category.service;

import com.seulgae.techblog.category.dto.response.CategoryResponseDTO;
import com.seulgae.techblog.category.repository.Category;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 카테고리 엔티티와 글 수를 HTTP 응답 DTO 트리로 조립한다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see CategoryResponseDTO
 */
public final class CategoryResponseAssembler {

    private CategoryResponseAssembler() {
    }

    /**
     * 정렬된 카테고리를 그룹별로 묶고 글 수를 붙인다.
     *
     * @param categories 정렬 순서대로 조회한 카테고리
     * @param counts 카테고리 식별자별 삭제되지 않은 글 수
     * @return 그룹별 카테고리 트리
     */
    public static List<CategoryResponseDTO> toTree(List<Category> categories, Map<String, Long> counts) {
        Map<String, String> labels = new LinkedHashMap<>();
        Map<String, List<CategoryResponseDTO.Sub>> subs = new LinkedHashMap<>();
        for (Category c : categories) {
            labels.putIfAbsent(c.getGroupId(), c.getGroupLabel());
            subs.computeIfAbsent(c.getGroupId(), id -> new ArrayList<>())
                    .add(new CategoryResponseDTO.Sub(c.getId(), c.getLabel(), counts.getOrDefault(c.getId(), 0L)));
        }
        List<CategoryResponseDTO> tree = new ArrayList<>();
        subs.forEach((groupId, list) -> tree.add(CategoryResponseDTO.builder()
                .groupId(groupId)
                .groupLabel(labels.get(groupId))
                .subs(list)
                .build()));
        return List.copyOf(tree);
    }
}
