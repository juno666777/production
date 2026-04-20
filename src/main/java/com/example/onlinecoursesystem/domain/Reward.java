package com.example.onlinecoursesystem.domain;

import jakarta.persistence.*;
import lombok.Data;

import java.io.Serializable;
import java.sql.Timestamp;

@Data
@Entity
@Table(name = "rewards")
public class Reward implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * 兑换该奖品需要的勋章值
     */
    @Column(nullable = false)
    private int costValue;

    /**
     * 库存，null 表示无限/虚拟奖品
     */
    private Integer stock;

    @Column(name = "created_at", updatable = false)
    private Timestamp createdAt;
}

