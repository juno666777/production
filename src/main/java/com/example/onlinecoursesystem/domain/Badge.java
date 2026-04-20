package com.example.onlinecoursesystem.domain;

import jakarta.persistence.*;
import lombok.Data;

import java.io.Serializable;
import java.sql.Timestamp;

@Data
@Entity
@Table(name = "badges")
public class Badge implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * 对应哪门课程资料，可以为空表示通用勋章
     */
    @ManyToOne
    @JoinColumn(name = "material_id")
    private CourseMaterial material;

    /**
     * 勋章值，用于在商店兑换奖品
     */
    @Column(nullable = false)
    private int value = 10;

    /**
     * 前端展示使用的图标类名，例如 Bootstrap Icons: bi-award
     */
    private String iconClass = "bi-award";

    @Column(name = "created_at", updatable = false)
    private Timestamp createdAt;
}

