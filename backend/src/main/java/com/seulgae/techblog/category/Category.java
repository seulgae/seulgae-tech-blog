package com.seulgae.techblog.category;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 글 카테고리 (그룹 > 하위). Flyway 시드로만 바뀝니다. */
@Entity
@Table(name = "categories")
public class Category {

    @Id
    private String id;

    @Column(name = "group_id", nullable = false)
    private String groupId;

    @Column(name = "group_label", nullable = false)
    private String groupLabel;

    @Column(nullable = false)
    private String label;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected Category() {
    }

    public String getId() { return id; }
    public String getGroupId() { return groupId; }
    public String getGroupLabel() { return groupLabel; }
    public String getLabel() { return label; }
    public int getSortOrder() { return sortOrder; }
}
