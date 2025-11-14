package com.example.aiorch.application;


import akka.javasdk.annotations.Component;
import akka.javasdk.annotations.StepName;
import akka.javasdk.client.ComponentClient;
import akka.javasdk.workflow.Workflow;
import com.example.aiorch.domain.AdjudicationResult;
import com.example.aiorch.domain.ClaimsProcessingState;
import com.example.aiorch.domain.ScreeningResult;
import com.example.aiorch.domain.VettingResult;
import com.example.api.DentalClaim;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * Workflow to orchestrate dental claims processing through Screening -> Vetting -> Adjudication agents
 */
@Component(id = "claims-processing-workflow")
public class ClaimsProcessingWorkflow extends Workflow<ClaimsProcessingState> {

    private static final Logger logger = LoggerFactory.getLogger(ClaimsProcessingWorkflow.class);
    private final ComponentClient componentClient;

    public ClaimsProcessingWorkflow(ComponentClient componentClient) {
        this.componentClient = componentClient;
    }

    @Override
    public WorkflowSettings settings() {
        return WorkflowSettings.builder()
            .defaultStepTimeout(Duration.ofMinutes(5))
            .build();
    }

    @Override
    public ClaimsProcessingState emptyState() {
        return new ClaimsProcessingState(null, null, null, null, ClaimsProcessingState.ProcessingStatus.UNDEFINED);
    }

    /**
     * Start the claims processing workflow with a dental claim
     */
    public Effect<String> startProcessing(DentalClaim dentalClaim) {
        logger.info("Starting claims processing workflow for claim: {}", dentalClaim.claimMetadata().claimNumber());

        // Check for deduplication - only start if state is empty (UNDEFINED)
        if (currentState().processingStatus() != ClaimsProcessingState.ProcessingStatus.UNDEFINED) {
            logger.warn("Workflow already started for claim: {} with status: {}",
                       dentalClaim.claimMetadata().claimNumber(),
                       currentState().processingStatus());
            return effects().reply("Workflow already in progress with status: " + currentState().processingStatus());
        }

        ClaimsProcessingState initialState = ClaimsProcessingState.initial(dentalClaim);

        return effects()
            .updateState(initialState)
            .transitionTo(ClaimsProcessingWorkflow::screeningStep)
            .thenReply("Claims processing started for claim: " + dentalClaim.claimMetadata().claimNumber());
    }

    /**
     * Step 1: Screening Agent - Validate claim type and completeness
     */
    @StepName("screening")
    private StepEffect screeningStep() {
        logger.info("Executing screening step for claim: {}", currentState().dentalClaim().claimMetadata().claimNumber());

        var screeningResult = componentClient
            .forAgent()
            .inSession(commandContext().workflowId()+"-screening")
            .method(ScreeningAgent::screenClaim)
            .invoke(currentState().dentalClaim());

        return onScreeningComplete(screeningResult);
    }

    /**
     * Handle screening result
     */
    private StepEffect onScreeningComplete(ScreeningResult screeningResult) {
        logger.info("Screening completed with status: {} for claim: {}",
                   screeningResult.screeningStatus(),
                   currentState().dentalClaim().claimMetadata().claimNumber());

        ClaimsProcessingState updatedState = currentState().withScreeningResult(screeningResult);

        // Check screening status and route accordingly
        return switch (screeningResult.screeningStatus()) {
            case PASSED -> stepEffects()
                .updateState(updatedState)
                .thenTransitionTo(ClaimsProcessingWorkflow::vettingStep);

            case REQUIRES_ATTENTION -> stepEffects()
                .updateState(updatedState.withHumanReview())
                .thenPause();

            case FAILED -> stepEffects()
                .updateState(updatedState.withFailure())
                .thenPause();
        };
    }

    /**
     * Step 2: Vetting Agent - Validate against business rules and benefit schedules
     */
    @StepName("vetting")
    private StepEffect vettingStep() {
        logger.info("Executing vetting step for claim: {}", currentState().dentalClaim().claimMetadata().claimNumber());

        var vettingResult = componentClient
                .forAgent()
                .inSession(commandContext().workflowId()+"vetting")
            .method(VettingAgent::vetClaim)
            .invoke(currentState().dentalClaim());

        return onVettingComplete(vettingResult);
    }

    /**
     * Handle vetting result
     */
    private StepEffect onVettingComplete(VettingResult vettingResult) {
        logger.info("Vetting completed with status: {} for claim: {}",
                   vettingResult.overallStatus(),
                   currentState().dentalClaim().claimMetadata().claimNumber());

        ClaimsProcessingState updatedState = currentState().withVettingResult(vettingResult);

        // Check vetting status and route accordingly
        return switch (vettingResult.overallStatus()) {
            case APPROVED -> stepEffects()
                .updateState(updatedState)
                .thenTransitionTo(ClaimsProcessingWorkflow::adjudicationStep);

            case REQUIRES_REVIEW -> stepEffects()
                .updateState(updatedState.withHumanReview())
                .thenPause();

            case REJECTED -> stepEffects()
                .updateState(updatedState.withFailure())
                .thenPause();
        };
    }

    /**
     * Step 3: Adjudication Agent - Compute payable amounts and benefit calculations
     */
    @StepName("adjudication")
    private StepEffect adjudicationStep() {
        logger.info("Executing adjudication step for claim: {}", currentState().dentalClaim().claimMetadata().claimNumber());

        var adjudicationResult = componentClient
            .forAgent()
            .inSession(commandContext().workflowId()+"adjudication")
            .method(AdjudicationAgent::adjudicateClaim)
            .invoke(currentState().dentalClaim());

        return onAdjudicationComplete(adjudicationResult);
    }

    /**
     * Handle adjudication result - final step
     */
    private StepEffect onAdjudicationComplete(AdjudicationResult adjudicationResult) {
        logger.info("Adjudication completed with status: {} for claim: {}",
                   adjudicationResult.adjudicationStatus(),
                   currentState().dentalClaim().claimMetadata().claimNumber());

        ClaimsProcessingState completedState = currentState().withAdjudicationResult(adjudicationResult);

        // Check adjudication status and route accordingly
        return switch (adjudicationResult.adjudicationStatus()) {
            case APPROVED_FOR_PAYMENT, PARTIAL_PAYMENT -> {
                logger.info("Claims processing workflow completed successfully for claim: {}",
                           currentState().dentalClaim().claimMetadata().claimNumber());
                yield stepEffects()
                    .updateState(completedState)
                    .thenPause();
            }

            case REQUIRES_MANUAL_REVIEW -> stepEffects()
                .updateState(completedState.withHumanReview())
                .thenPause();

            case PAYMENT_DENIED -> stepEffects()
                .updateState(completedState.withFailure())
                .thenPause();
        };
    }

    /**
     * Get the current workflow state
     */
    public ReadOnlyEffect<ClaimsProcessingState> getWorkflowState() {
        return effects().reply(currentState());
    }
}