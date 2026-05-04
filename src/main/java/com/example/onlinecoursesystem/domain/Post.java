package com.example.onlinecoursesystem.domain;

import jakarta.persistence.*;
import lombok.Data;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Data
public class Post implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    private String imageUrl;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    private LocalDateTime createdAt;

    private Boolean isReported = false;

    private Integer reportCount = 0;

    private String reportReason;

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    @org.hibernate.annotations.BatchSize(size = 20)
    private List<Comment> comments = new ArrayList<>();

    public List<Comment> getActiveComments() {
        return comments.stream()
                .filter(c -> c.getIsDeleted() == null || !c.getIsDeleted())
                .collect(java.util.stream.Collectors.toList());
    }

    public long getActiveCommentCount() {
        return comments.stream()
                .filter(c -> c.getIsDeleted() == null || !c.getIsDeleted())
                .count();
    }

    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    @org.hibernate.annotations.BatchSize(size = 20)
    private List<PostLike> likes = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
