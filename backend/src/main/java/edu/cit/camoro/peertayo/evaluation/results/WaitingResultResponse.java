package edu.cit.camoro.peertayo.evaluation.results;

/** A form with ratings about this person that isn't released yet (BR-007). Says nothing about the ratings themselves. */
public record WaitingResultResponse(Long evaluationId, String title, Long createdById) {}
