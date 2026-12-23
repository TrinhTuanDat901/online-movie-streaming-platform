package com.movieplatform.entity;

import com.movieplatform.enums.IssueCategory;
import com.movieplatform.enums.IssueStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "issue_reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IssueReport extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_user_id")
    private User reporter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "film_id", nullable = false)
    private Film film;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "episode_id")
    private Episode episode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "streaming_source_id")
    private StreamingSource streamingSource;

    @Enumerated(EnumType.STRING)
    @Column(name = "issue_category", nullable = false, length = 30)
    private IssueCategory issueCategory;

    @Column(name = "note", length = 500)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private IssueStatus status = IssueStatus.OPEN;

    @Column(name = "resolution_note", length = 1000)
    private String resolutionNote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by_staff_id")
    private User resolvedByStaff;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    public void assignInProgress() {
        this.status = IssueStatus.IN_PROGRESS;
    }

    public void resolve(String resolutionNote, User staff) {
        this.status = IssueStatus.RESOLVED;
        this.resolutionNote = resolutionNote;
        this.resolvedByStaff = staff;
        this.resolvedAt = LocalDateTime.now();
    }

    public void reject(String resolutionNote, User staff) {
        this.status = IssueStatus.REJECTED;
        this.resolutionNote = resolutionNote;
        this.resolvedByStaff = staff;
        this.resolvedAt = LocalDateTime.now();
    }
}
