package edu.cit.camoro.peertayo.evaluation.entity;

import edu.cit.camoro.peertayo.auth.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "evaluations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvaluationForm {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 4000)
    private String description;

    @Column(name = "deadline", nullable = false)
    private LocalDateTime deadline;

    @Column(nullable = false, length = 30)
    private String status;

    @Enumerated(EnumType.STRING)
    @Column(name = "evaluation_mode", nullable = false, length = 20)
    @Builder.Default
    private EvaluationMode evaluationMode = EvaluationMode.ANONYMOUS;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "permanently_closed", nullable = false)
    @Builder.Default
    private boolean permanentlyClosed = false;

    /** BR-007: until this is true, only the facilitator can see the results. */
    @Column(name = "results_released", nullable = false)
    @Builder.Default
    private boolean resultsReleased = false;

    /** Still open: anyone who hasn't submitted can, and should, still rate. */
    public boolean acceptsRatings() {
        return deletedAt == null
                && !"CLOSED".equalsIgnoreCase(status)
                && deadline.isAfter(LocalDateTime.now());
    }
}
