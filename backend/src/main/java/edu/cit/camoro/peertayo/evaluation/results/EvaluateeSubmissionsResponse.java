package edu.cit.camoro.peertayo.evaluation.results;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class EvaluateeSubmissionsResponse {
    private Long evaluateeId;
    private String evaluateeName;
    private String evaluationMode;
    private boolean evaluatorIdentitiesVisible;
    private Integer submittedCount;
    private Integer totalCount;
    private Double overallAverage;
    private List<CriterionAverageResponse> criteriaAverages;
    private List<EvaluationCommentResponse> comments;
    private List<EvaluatorSubmissionResponse> evaluators;
}
