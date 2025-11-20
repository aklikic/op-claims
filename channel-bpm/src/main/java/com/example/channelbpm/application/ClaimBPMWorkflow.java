package com.example.channelbpm.application;

import akka.Done;
import akka.javasdk.annotations.Component;
import akka.javasdk.annotations.StepName;
import akka.javasdk.http.HttpClientProvider;
import akka.javasdk.workflow.Workflow;
import com.example.api.DentalClaim;
import com.example.api.ProcessingStatus;
import com.example.channelbpm.domain.ClaimBPMState;
import com.example.channelbpm.domain.HITLFeedback;
import com.example.channelbpm.infrastructure.HttpAiOrchestratorClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static java.time.temporal.ChronoUnit.MINUTES;

/**
 * Workflow that mocks the BPM system for managing dental claim processing.
 * Coordinates between the UI and the AI Orchestrator service.
 */
@Component(id = "claim-bpm-workflow")
public class ClaimBPMWorkflow extends Workflow<ClaimBPMState> {

  private static final Logger logger = LoggerFactory.getLogger(ClaimBPMWorkflow.class);
  private final HttpClientProvider httpClientProvider;

  public ClaimBPMWorkflow(HttpClientProvider httpClientProvider) {
    this.httpClientProvider = httpClientProvider;
  }

  @Override
  public WorkflowSettings settings() {
    return WorkflowSettings.builder()
      .defaultStepTimeout(Duration.of(5, MINUTES))
      .defaultStepRecovery(maxRetries(5).failoverTo(ClaimBPMWorkflow::failed))
      .build();
  }

  @StepName("submit-to-ai-orch")
  private StepEffect submitToAIOrchStep() {
    logger.info("Submitting claim {} to AI Orchestrator", currentState().claimId());

    getAiOrchestratorClient().submitClaim(currentState().claimId(), currentState().claimForm());

    return stepEffects()
      .thenTransitionTo(ClaimBPMWorkflow::waitForCompletionStep);
  }

  @StepName("failed")
  private StepEffect failed() {

    logger.info("Claim {} failed", currentState().claimId());

    return stepEffects().thenEnd();
  }

  @StepName("wait-for-completion")
  private StepEffect waitForCompletionStep() {
    // This step waits for events from the AI Orchestrator consumer
    // The consumer will update the state and potentially require HITL
    logger.info("Waiting for AI Orchestrator to complete processing claim {}", currentState().claimId());

    if (currentState().status() == ProcessingStatus.HITL_REQUIRED) {
      logger.info("HITL required for claim {}", currentState().claimId());
      return stepEffects().thenPause();
    } else if (currentState().status() == ProcessingStatus.COMPLETED) {
      logger.info("Claim {} processing completed", currentState().claimId());
      return stepEffects().thenEnd();
    } else if (currentState().status() == ProcessingStatus.FAILED) {
      logger.error("Claim {} processing failed: {}",
        currentState().claimId(),
        currentState().errorMessage().orElse("Unknown error"));
      return stepEffects().thenEnd();
    } else {
      // Still processing, pause and wait for consumer updates
      // The workflow will be resumed by the consumer when state changes
      return stepEffects().thenPause();
    }
  }

  /**
   * Starts the claim processing workflow
   */
  public Effect<String> start(DentalClaim claimForm) {
    if (currentState() != null) {
      return effects().error("Workflow already started");
    }

    String claimId = commandContext().workflowId();
    logger.info("Starting claim BPM workflow for claim {}", claimId);

    var initialState = ClaimBPMState.createNew(claimId, claimForm);

    return effects()
      .updateState(initialState)
      .transitionTo(ClaimBPMWorkflow::submitToAIOrchStep)
      .thenReply("Claim accepted for processing");
  }

  /**
   * Gets the current status of the claim
   */
  public ReadOnlyEffect<ClaimStatusResponse> getStatus() {
    if (currentState() == null) {
      return effects().error("Workflow not started");
    }

    return effects().reply(new ClaimStatusResponse(
      currentState().claimId(),
      currentState().status(),
      currentState().currentStage(),
      currentState().activeHITLRequest(),
      currentState().statusHistory(),
      currentState().errorMessage()
    ));
  }

  /**
   * Submits HITL feedback to resume the workflow
   */
  public Effect<String> submitHITLFeedback(HITLFeedback feedback) {
    if (currentState() == null) {
      return effects().error("Workflow not started");
    }

    if (!feedback.isValid()) {
      return effects().error("Invalid HITL feedback");
    }

    if (currentState().status() != ProcessingStatus.HITL_REQUIRED) {
      return effects().error("HITL not required for this claim");
    }

    logger.info("HITL feedback received for claim {}: {}",
      currentState().claimId(), feedback.feedback());

    var newState = currentState()
      .withStatus(ProcessingStatus.HITL_SUBMITTED)
      .withoutHITLRequest();

    getAiOrchestratorClient().submitFeedback(feedback);

    return effects()
      .updateState(newState)
      .transitionTo(ClaimBPMWorkflow::waitForCompletionStep)
      .thenReply("HITL feedback submitted");
  }

  /**
   * Always create the client with injected provider, this will keep a correct trace context propagation
   */
  private HttpAiOrchestratorClient getAiOrchestratorClient() {
    return new HttpAiOrchestratorClient(httpClientProvider);
  }

  /**
   * Notifies the workflow of a status update from the AI Orchestrator
   */
  public Effect<Done> notifyStatusUpdate(ProcessingStatus status) {
    if (currentState() == null) {
      return effects().error("Workflow not started");
    }
    if (currentState().status() == status) {
      return effects().reply(Done.getInstance());
    }

    logger.info("Received status update for claim {}: {}",
      currentState().claimId(), status);

    var newState = currentState().withStatus(status);

    if (status == ProcessingStatus.COMPLETED || status == ProcessingStatus.FAILED) {
      // Resume the workflow which will end it
      return effects()
        .updateState(newState)
        .transitionTo(ClaimBPMWorkflow::waitForCompletionStep)
        .thenReply(Done.getInstance());
    } else if (status == ProcessingStatus.HITL_REQUIRED) {
      // Just update state, workflow is already paused
      return effects()
        .updateState(newState)
        .pause()
        .thenReply(Done.getInstance());
    } else {
      // Update state and resume to wait-for-completion step
      return effects()
        .updateState(newState)
        .transitionTo(ClaimBPMWorkflow::waitForCompletionStep)
        .thenReply(Done.getInstance());
    }
  }

  /**
   * Sets an HITL request and pauses the workflow
   */
  public Effect<Done> requireHITL(String question) {
    if (currentState() == null) {
      return effects().error("Workflow not started");
    }

    if (currentState().status() == ProcessingStatus.HITL_REQUIRED) {
      return effects().reply(Done.getInstance());
    }

    logger.info("HITL required for claim {}",
      currentState().claimId());

    var hitlRequest = new ClaimBPMState.HITLRequest(
      question,
      java.time.ZonedDateTime.now()
    );

    var newState = currentState().withHITLRequest(hitlRequest);

    return effects()
      .updateState(newState)
      .pause()
      .thenReply(Done.getInstance());
  }


  /**
   * Response record for status queries
   */
  public record ClaimStatusResponse(
    String claimId,
    ProcessingStatus status,
    Optional<String> currentStage,
    Optional<ClaimBPMState.HITLRequest> activeHITLRequest,
    List<ClaimBPMState.StatusUpdate> statusHistory,
    Optional<String> errorMessage
  ) {
  }
}