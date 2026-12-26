package edu.cit.camoro.peertayo.evaluation.form;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class CreatedEvaluationListItemResponse {
    private Long id;
    private String title;
    private LocalDateTime deadline;
    private LocalDateTime createdAt;
    private String submissionProgress;
    private String status;
    private String evaluationMode;
    private String description;
    private long submissionCount;
    private boolean permanentlyClosed;
    private boolean resultsReleased;
}
