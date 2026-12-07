package com.seulgae.techblog.category.repository;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 글 카테고리(그룹 > 하위) 엔티티이며 Flyway 시드로만 바뀐다.
 *
 * @author seulgae
 * @version 1.0, 패키지 재배치와 Javadoc 형식 통일
 * @see CategoryRepository
 */
@Entity
@Table(name = "tb_blog_category")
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

    /** JPA 가 사용하는 기본 생성자이다. */
    protected Category() {
    }

    /** @return 카테고리 식별자 */
    public String getId() { return id; }

    /** @return 그룹 식별자 */
    public String getGroupId() { return groupId; }

    /** @return 그룹 표시 이름 */
    public String getGroupLabel() { return groupLabel; }

    /** @return 카테고리 표시 이름 */
    public String getLabel() { return label; }

    /** @return 정렬 순서 */
    public int getSortOrder() { return sortOrder; }
}
