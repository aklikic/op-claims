package com.example.aiorch.domain;

import com.example.api.DentalClaim;
import java.util.List;
import java.util.ArrayList;
import java.util.Optional;

/**
 * State record for the Claims Processing Workflow containing the dental claim and results from each processing step
 */
public record ClaimsProcessingState(
    DentalClaim dentalClaim,
    ScreeningResult screeningResult,
    VettingResult vettingResult,
    AdjudicationResult adjudicationResult,
    ProcessingStatus processingStatus,
    List<ClaimsProgressEvaluation> orchestrationEvaluations,
    int processingRound,
    Optional<String> hitlReason,
    Optional<String> hitlFeedback
) {

    public static ClaimsProcessingState initial(DentalClaim dentalClaim) {
        return new ClaimsProcessingState(
            dentalClaim,
            null,
            null,
            null,
            ProcessingStatus.UNDEFINED,
            new ArrayList<>(),
            0,
            Optional.empty(),
                Optional.empty()
        );
    }

    public ClaimsProcessingState withScreeningResult(ScreeningResult result) {
        return new ClaimsProcessingState(dentalClaim, result, vettingResult, adjudicationResult, processingStatus, orchestrationEvaluations, processingRound, hitlReason, hitlFeedback);
    }

    public ClaimsProcessingState withVettingResult(VettingResult result) {
        return new ClaimsProcessingState(dentalClaim, screeningResult, result, adjudicationResult, processingStatus, orchestrationEvaluations, processingRound, hitlReason, hitlFeedback);
    }

    public ClaimsProcessingState withAdjudicationResult(AdjudicationResult result) {
        return new ClaimsProcessingState(dentalClaim, screeningResult, vettingResult, result, processingStatus, orchestrationEvaluations, processingRound, hitlReason, hitlFeedback);
    }

    public ClaimsProcessingState withFailure() {
        return new ClaimsProcessingState(dentalClaim, screeningResult, vettingResult, adjudicationResult, ProcessingStatus.FAILED, orchestrationEvaluations, processingRound, hitlReason, hitlFeedback);
    }


    public ClaimsProcessingState withOrchestrationEvaluation(ClaimsProgressEvaluation evaluation) {
        var updatedEvaluations = new ArrayList<>(orchestrationEvaluations);
        updatedEvaluations.add(evaluation);

        // Map ProcessingStatus based on ClaimsProgressEvaluation
        ProcessingStatus newStatus = mapProcessingStatus(evaluation);
        Optional<String> newHitlReason = evaluation.isHITL().answer() ?
            Optional.of(evaluation.isHITL().reason()) : Optional.empty();

        return new ClaimsProcessingState(dentalClaim, screeningResult, vettingResult, adjudicationResult,
            newStatus, updatedEvaluations,processingRound + 1, newHitlReason, null);
    }

    public ClaimsProcessingState withHitlFeedbackReceived(String hitlFeedback) {

        return new ClaimsProcessingState(dentalClaim, screeningResult, vettingResult, adjudicationResult,
                ProcessingStatus.HITL_FEEDBACK_RECEIVED, orchestrationEvaluations,processingRound +1, hitlReason, Optional.ofNullable(hitlFeedback));
    }

    private ProcessingStatus mapProcessingStatus(ClaimsProgressEvaluation evaluation) {
        // If claim is fully processed, mark as completed
        if (evaluation.isClaimProcessed().answer()) {
            return ProcessingStatus.COMPLETED;
        }

        // If HITL is required, mark as HITL
        if (evaluation.isHITL().answer()) {
            return ProcessingStatus.HITL;
        }

        // If in a processing loop, mark as HITL for human intervention
        if (evaluation.isInLoop().answer()) {
            return ProcessingStatus.HITL;
        }

        // If no progress is being made, mark as HITL for review
        if (!evaluation.isProgressBeingMade().answer()) {
            return ProcessingStatus.HITL;
        }

        // Otherwise, continue with current status or next step based on nextAgent
        String nextAgent = evaluation.nextAgent().answer();
        return switch (nextAgent) {
            case "screening-agent" -> ProcessingStatus.SCREENING;
            case "vetting-agent" -> ProcessingStatus.VETTING;
            case "adjudication-agent" -> ProcessingStatus.ADJUDICATION;
            default -> processingStatus; // Keep current status if unknown agent
        };
    }

    public enum ProcessingStatus {
        UNDEFINED,
        SCREENING,
        VETTING,
        ADJUDICATION,
        COMPLETED,
        FAILED,
        HITL,
        HITL_FEEDBACK_RECEIVED
    }
}