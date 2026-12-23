package com.movieplatform.entity;

import com.movieplatform.enums.CommentStatus;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "comments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Comment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "film_id", nullable = false)
    private Film film;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_comment_id")
    private Comment parentComment;

    @Column(name = "content", nullable = false, length = 1000)
    private String content;

    @Column(name = "has_spoiler", nullable = false)
    @Builder.Default
    private Boolean hasSpoiler = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private CommentStatus status = CommentStatus.PUBLISHED;

    public void markSpoiler() {
        this.hasSpoiler = true;
    }

    public void hide() {
        this.status = CommentStatus.HIDDEN;
    }

    public void restore() {
        this.status = CommentStatus.PUBLISHED;
    }
}
