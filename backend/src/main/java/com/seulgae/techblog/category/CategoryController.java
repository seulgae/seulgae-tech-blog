package com.seulgae.techblog.category;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** 카테고리 트리와 글 수를 돌려줍니다. */
@RestController
public class CategoryController {

    public record Sub(String id, String label, long count) {}
    public record Group(String groupId, String groupLabel, List<Sub> subs) {}

    private final CategoryRepository categoryRepository;

    public CategoryController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GetMapping("/api/categories")
    @Transactional(readOnly = true)
    public List<Group> categories() {
        Map<String, Long> counts = new HashMap<>();
        for (Object[] row : categoryRepository.countLivePostsByCategory()) {
            counts.put((String) row[0], ((Number) row[1]).longValue());
        }
        Map<String, Group> groups = new LinkedHashMap<>();
        for (Category c : categoryRepository.findAllByOrderBySortOrder()) {
            groups.computeIfAbsent(c.getGroupId(), id -> new Group(id, c.getGroupLabel(), new ArrayList<>()))
                    .subs().add(new Sub(c.getId(), c.getLabel(), counts.getOrDefault(c.getId(), 0L)));
        }
        return List.copyOf(groups.values());
    }
}
