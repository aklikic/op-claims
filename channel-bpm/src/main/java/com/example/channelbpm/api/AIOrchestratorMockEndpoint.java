package com.example.channelbpm.api;

import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.annotations.http.Post;
import akka.javasdk.client.ComponentClient;
import com.example.api.ProcessingState;
import com.example.channelbpm.application.ClaimBPMWorkflow;
import com.example.channelbpm.domain.ProcessingStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * HTTP endpoint that mocks the AI Orchestrator Consumer.
 * Allows external systems to simulate AI Orchestrator events for testing.
 */
@HttpEndpoint("/ai-orchestrator/mock")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class AIOrchestratorMockEndpoint {

  private static final Logger logger = LoggerFactory.getLogger(AIOrchestratorMockEndpoint.class);

  private final ComponentClient componentClient;

  public AIOrchestratorMockEndpoint(ComponentClient componentClient) {
    this.componentClient = componentClient;
  }

  /**
   * Simulates a ClaimProcessingStateUpdated event from AI Orchestrator
   * This mimics what the consumer would do when receiving a status update event
   */
  @Post("/claims/{claimId}/status")
  public StatusUpdateResponse updateStatus(String claimId, StatusUpdateRequest request) {
    logger.info("Mock AI Orchestrator: Updating status for claim {} to {}", claimId, request.state());

    try {
      // Convert ProcessingState to ProcessingStatus (like the consumer does)
      var status = switch (request.state()) {
        case PROCESSING -> ProcessingStatus.PROCESSING;
        case COMPLETED -> ProcessingStatus.COMPLETED;
      };

      // Call the workflow method (like the consumer does)
      componentClient
        .forWorkflow(claimId)
        .method(ClaimBPMWorkflow::notifyStatusUpdate)
        .invoke(status);

      return new StatusUpdateResponse(
        "success",
        "Status updated to " + request.state()
      );
    } catch (Exception e) {
      logger.error("Failed to update status for claim {}", claimId, e);
      return new StatusUpdateResponse(
        "error",
        "Failed to update status: " + e.getMessage()
      );
    }
  }

  /**
   * Simulates a HITLFeedbackRequired event from AI Orchestrator
   * This mimics what the consumer would do when receiving an HITL request event
   */
  @Post("/claims/{claimId}/hitl")
  public HITLRequestResponse requestHITL(String claimId, HITLRequestRequest request) {
    logger.info("Mock AI Orchestrator: Requesting HITL for claim {} with question: {}",
      claimId, request.question());

    try {
      // Call the workflow method (like the consumer does)
      componentClient
        .forWorkflow(claimId)
        .method(ClaimBPMWorkflow::requireHITL)
        .invoke(request.question());

      return new HITLRequestResponse(
        "success",
        "HITL request submitted"
      );
    } catch (Exception e) {
      logger.error("Failed to request HITL for claim {}", claimId, e);
      return new HITLRequestResponse(
        "error",
        "Failed to request HITL: " + e.getMessage()
      );
    }
  }

  /**
   * Request record for status updates
   */
  public record StatusUpdateRequest(
    ProcessingState state
  ) {
  }

  /**
   * Response record for status updates
   */
  public record StatusUpdateResponse(
    String status,
    String message
  ) {
  }

  /**
   * Request record for HITL requests
   */
  public record HITLRequestRequest(
    String question
  ) {
  }

  /**
   * Response record for HITL requests
   */
  public record HITLRequestResponse(
    String status,
    String message
  ) {
  }

  /**
   * Response record for generic event processing
   */
  public record EventProcessingResponse(
    String status,
    String message
  ) {
  }
}
