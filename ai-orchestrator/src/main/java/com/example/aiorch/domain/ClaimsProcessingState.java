package com.example.aiorch.domain;

import com.example.api.DentalClaim;

/**
 * State record for the Claims Processing Workflow containing the dental claim and results from each processing step
 */
public record ClaimsProcessingState(
    DentalClaim dentalClaim,
    ScreeningResult screeningResult,
    VettingResult vettingResult,
    AdjudicationResult adjudicationResult,
    ProcessingStatus processingStatus
) {

    public static ClaimsProcessingState initial(DentalClaim dentalClaim) {
        return new ClaimsProcessingState(
            dentalClaim,
            null,
            null,
            null,
            ProcessingStatus.SCREENING
        );
    }

    public ClaimsProcessingState withScreeningResult(ScreeningResult result) {
        return new ClaimsProcessingState(dentalClaim, result, vettingResult, adjudicationResult, ProcessingStatus.VETTING);
    }

    public ClaimsProcessingState withVettingResult(VettingResult result) {
        return new ClaimsProcessingState(dentalClaim, screeningResult, result, adjudicationResult, ProcessingStatus.ADJUDICATION);
    }

    public ClaimsProcessingState withAdjudicationResult(AdjudicationResult result) {
        return new ClaimsProcessingState(dentalClaim, screeningResult, vettingResult, result, ProcessingStatus.COMPLETED);
    }

    public ClaimsProcessingState withFailure() {
        return new ClaimsProcessingState(dentalClaim, screeningResult, vettingResult, adjudicationResult, ProcessingStatus.FAILED);
    }

    public ClaimsProcessingState withHumanReview() {
        return new ClaimsProcessingState(dentalClaim, screeningResult, vettingResult, adjudicationResult, ProcessingStatus.HITL);
    }

    public enum ProcessingStatus {
        UNDEFINED,
        SCREENING,
        VETTING,
        ADJUDICATION,
        COMPLETED,
        FAILED,
        HITL
    }
}