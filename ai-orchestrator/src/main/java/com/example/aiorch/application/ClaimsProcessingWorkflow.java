package com.example.aiorch.application;


import akka.javasdk.JsonSupport;
import akka.javasdk.annotations.Component;
import akka.javasdk.annotations.StepName;
import akka.javasdk.client.ComponentClient;
import akka.javasdk.workflow.Workflow;
import akka.javasdk.agent.AgentRegistry;
import com.example.aiorch.domain.AdjudicationResult;
import com.example.aiorch.domain.ClaimsProcessingState;
import com.example.aiorch.domain.ClaimsProgressEvaluation;
import com.example.aiorch.domain.ScreeningResult;
import com.example.aiorch.domain.VettingResult;
import com.example.api.DentalClaim;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * Workflow to orchestrate dental claims processing through Screening -> Vetting -> Adjudication agents
 */
@Component(id = "claims-processing-workflow")
public class ClaimsProcessingWorkflow extends Workflow<ClaimsProcessingState> {

    private static final Logger logger = LoggerFactory.getLogger(ClaimsProcessingWorkflow.class);
    private final ComponentClient componentClient;
    private final AgentRegistry agentRegistry;

    public ClaimsProcessingWorkflow(ComponentClient componentClient, AgentRegistry agentRegistry) {
        this.componentClient = componentClient;
        this.agentRegistry = agentRegistry;
    }

    @Override
    public WorkflowSettings settings() {
        return WorkflowSettings.builder()
            .defaultStepTimeout(Duration.ofMinutes(5))
            .stepRecovery(
                    ClaimsProcessingWorkflow::vettingStep,
                    maxRetries(2).failoverTo(ClaimsProcessingWorkflow::vettingFailureStep)
            )
            .stepRecovery(
                    ClaimsProcessingWorkflow::adjudicationStep,
                    maxRetries(2).failoverTo(ClaimsProcessingWorkflow::adjudicationFailureStep)
            )

            .build();
    }

    @Override
    public ClaimsProcessingState emptyState() {
        return new ClaimsProcessingState(null, null, null, null, ClaimsProcessingState.ProcessingStatus.UNDEFINED,
            List.of(),  0, Optional.empty(), Optional.empty());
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
            .transitionTo(ClaimsProcessingWorkflow::orchestrationStep)
            .thenReply("Claims processing started for claim: " + dentalClaim.claimMetadata().claimNumber());
    }

    /**
     * Orchestration Step - Evaluate progress and determine next action
     */
    @StepName("orchestration")
    private StepEffect orchestrationStep() {
        logger.info("Executing orchestration step for claim: {}", currentState().dentalClaim().claimMetadata().claimNumber());

        // Get worker agents from registry
        var workerAgents = agentRegistry.agentsWithRole("worker");

        // Build participant names from registry
        List<String> participantNames = workerAgents.stream()
                .map(agent -> agent.id())
                .toList();

        // Build team description from registry
        String teamDescription = workerAgents.stream()
                .map(agent -> agent.id() + ": " + agent.description())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("No agents available");

        var progressRequest = new ClaimsOrchestrationAgent.ProgressRequest(
            currentState().dentalClaim().claimMetadata().claimNumber(),
            determineCurrentTask(),
            teamDescription,
            participantNames,
            currentState().processingRound()
        );

        var orchestrationResult = componentClient
            .forAgent()
            .inSession(getClaimsOrchestrationAgentSessionId())
            .method(ClaimsOrchestrationAgent::evaluateProcessingProgress)
            .invoke(progressRequest);

        return onOrchestrationComplete(orchestrationResult);
    }

    private String getClaimsOrchestrationAgentSessionId(){
        //return commandContext().workflowId() + "-orchestration"
        return commandContext().workflowId();
    }

    @StepName("hitl-feedback-step")
    private StepEffect hitlFeedbackStep() {
        logger.info("Processing HITL feedback for claim: {}",
                currentState().dentalClaim().claimMetadata().claimNumber());

        // Get worker agents from registry for HITL feedback processing
        var workerAgents = agentRegistry.agentsWithRole("worker");
        List<String> participantNames = workerAgents.stream()
                .map(agent -> agent.id())
                .toList();
        String teamDescription = workerAgents.stream()
                .map(agent -> agent.id() + ": " + agent.description())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("No agents available");

        // Get the original issue that required HITL (from the last evaluation)
        String originalIssue = currentState().hitlReason()
                .orElse("Human intervention was required");

        var hitlRequest = new HITLFeedbackProcessingAgent.HITLFeedbackRequest(
                currentState().dentalClaim().claimMetadata().claimNumber(),
                originalIssue,
                currentState().hitlFeedback().get(),
                teamDescription,
                participantNames,
                currentState().processingRound()
        );

        var hitlProcessingResult = componentClient
                .forAgent()
                .inSession(getHITLFeedbackProcessingAgentSessionId())
                .method(HITLFeedbackProcessingAgent::processHITLFeedback)
                .invoke(hitlRequest);

        return onOrchestrationComplete(hitlProcessingResult);

    }

    private String getHITLFeedbackProcessingAgentSessionId(){
        //return commandContext().workflowId() + "-hitl-feedback"
        return commandContext().workflowId();
    }

    private String determineCurrentTask() {
        return switch (currentState().processingStatus()) {
            case UNDEFINED -> "Initial claim processing - determine first step";
            case SCREENING -> "Screening completed. Determine next step. Here is the screening result in JSON format: "+JsonSupport.encodeToString(currentState().screeningResult());
            case VETTING -> "Vetting completed. Determine next step. Here is the vetting result in JSON format: "+JsonSupport.encodeToString(currentState().vettingResult());
            case ADJUDICATION -> "Adjudication completed. Determine next step. Here is the screening result in JSON format: "+JsonSupport.encodeToString(currentState().adjudicationResult());
            case COMPLETED -> "Claim processing completed";
            case FAILED -> "Claim processing failed";
            case HITL -> "Human intervention required";
            case HITL_FEEDBACK_RECEIVED ->  "Human intervention received";
        };
    }

    private StepEffect onOrchestrationComplete(ClaimsProgressEvaluation evaluation) {
        logger.info("Orchestration evaluation completed for claim: {} - isClaimProcessed: {}, isHITL: {}, nextAgent: {}",
            currentState().dentalClaim().claimMetadata().claimNumber(),
            evaluation.isClaimProcessed().answer(),
            evaluation.isHITL().answer(),
            evaluation.nextAgent().answer());

        ClaimsProcessingState updatedState = currentState().withOrchestrationEvaluation(evaluation);

        // Check evaluation results and route accordingly
        if (evaluation.isClaimProcessed().answer() ) {
            logger.info("Claim processing completed for claim: {}", currentState().dentalClaim().claimMetadata().claimNumber());
            return stepEffects()
                .updateState(updatedState)
                .thenEnd(); // End workflow
        }

        if (evaluation.isHITL().answer()) {
            logger.info("HITL required for claim: {} - reason: {}",
                currentState().dentalClaim().claimMetadata().claimNumber(),
                evaluation.isHITL().reason());
            return stepEffects()
                .updateState(updatedState)
                .thenPause(); // Pause for human intervention
        }

        // Route to next agent based on orchestration decision
        String nextAgent = evaluation.nextAgent().answer();
        return switch (nextAgent) {
            case "screening-agent" -> stepEffects()
                .updateState(updatedState)
                .thenTransitionTo(ClaimsProcessingWorkflow::screeningStep);
            case "vetting-agent" -> stepEffects()
                .updateState(updatedState)
                .thenTransitionTo(ClaimsProcessingWorkflow::vettingStep);
            case "adjudication-agent" -> stepEffects()
                .updateState(updatedState)
                .thenTransitionTo(ClaimsProcessingWorkflow::adjudicationStep);
            default -> {
                logger.warn("Unknown agent specified by orchestrator: {}", nextAgent);
                yield stepEffects()
                    .updateState(updatedState.withFailure())
                    .thenEnd();
            }
        };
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

        // Always return to orchestration after screening for dynamic routing
        return stepEffects()
            .updateState(updatedState)
            .thenTransitionTo(ClaimsProcessingWorkflow::orchestrationStep);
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

        if(vettingResult.overallStatus()== VettingResult.VettingStatus.FAILED){
            throw new IllegalStateException("Vetting failed: "+vettingResult.notes());
        }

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

        // Always return to orchestration after vetting for dynamic routing
        return stepEffects()
            .updateState(updatedState)
            .thenTransitionTo(ClaimsProcessingWorkflow::orchestrationStep);
    }
    @StepName("vetting-failure")
    private StepEffect vettingFailureStep() {
        logger.info("Vetting failure for claim: {}",
                currentState().dentalClaim().claimMetadata().claimNumber());

        ClaimsProcessingState updatedState = currentState().withVettingResult(VettingResult.createFailedResult(currentState().dentalClaim().claimMetadata().claimNumber(),"Vetting failed after 2 retries"));

        // Always return to orchestration after vetting for dynamic routing
        return stepEffects()
                .updateState(updatedState)
                .thenTransitionTo(ClaimsProcessingWorkflow::orchestrationStep);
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

        // Always return to orchestration after adjudication for dynamic routing
        return stepEffects()
            .updateState(completedState)
            .thenTransitionTo(ClaimsProcessingWorkflow::orchestrationStep);
    }

    @StepName("adjudication-failure")
    private StepEffect adjudicationFailureStep() {
        logger.info("Adjudication failure for claim: {}",
                currentState().dentalClaim().claimMetadata().claimNumber());

        ClaimsProcessingState completedState = currentState().withAdjudicationResult(AdjudicationResult.createFailedResult(currentState().dentalClaim().claimMetadata().claimNumber(),"Adjudication failed"));

        // Always return to orchestration after adjudication for dynamic routing
        return stepEffects()
                .updateState(completedState)
                .thenTransitionTo(ClaimsProcessingWorkflow::orchestrationStep);
    }



    /**
     * Handle human feedback and resume workflow from HITL state
     */
    public Effect<String> processHITLFeedback(String humanFeedback) {
        if (currentState().processingStatus() != ClaimsProcessingState.ProcessingStatus.HITL) {
            logger.warn("HITL feedback received but workflow is not in HITL state. Current status: {}",
                       currentState().processingStatus());
            return effects().reply("Workflow is not currently in HITL state");
        }

        logger.info("Received HITL feedback for claim: {}",
                   currentState().dentalClaim().claimMetadata().claimNumber());

        return effects()
            .updateState(currentState().withHitlFeedbackReceived(humanFeedback))
            .transitionTo(ClaimsProcessingWorkflow::hitlFeedbackStep)
            .thenReply("HITL feedback processed, resuming workflow");
    }

    /**
     * Get the current workflow state
     */
    public ReadOnlyEffect<ClaimsProcessingState> getWorkflowState() {
        return effects().reply(currentState());
    }
}