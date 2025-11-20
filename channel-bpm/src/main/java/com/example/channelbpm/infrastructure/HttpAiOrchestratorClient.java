package com.example.channelbpm.infrastructure;

import akka.javasdk.http.HttpClient;
import akka.javasdk.http.HttpClientProvider;
import com.example.api.DentalClaim;
import com.example.channelbpm.application.AiOrchestratorClient;
import com.example.channelbpm.domain.HITLFeedback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HttpAiOrchestratorClient implements AiOrchestratorClient {

  private static final Logger logger = LoggerFactory.getLogger(HttpAiOrchestratorClient.class);

  private final HttpClient httpClient;

  public HttpAiOrchestratorClient(HttpClientProvider httpClientProvider) {
    this.httpClient = httpClientProvider.httpClientFor("ai-orchestrator");
  }

  @Override
  public void submitClaim(String claimId, DentalClaim dentalClaim) {
    logger.info("Submitting claim {} to AI Orchestrator", claimId);

    try {
      var response = httpClient
        .POST("/claims/" + claimId + "/submit")
        .withRequestBody(dentalClaim)
        .invoke();

      if (response.status().isSuccess()) {
        logger.info("Claim {} successfully submitted to AI Orchestrator", claimId);
      } else {
        logger.error("AI Orchestrator rejected claim {}: HTTP {}",
          claimId, response.status().intValue());
        throw new RuntimeException("AI Orchestrator rejected claim " + claimId);
      }

    } catch (Exception e) {
      logger.error("Exception while submitting claim {} to AI Orchestrator", claimId, e);
      throw e;
    }
  }

  @Override
  public void submitFeedback(HITLFeedback feedback) {
    logger.info("Submitting HITL feedback for claim {} to AI Orchestrator", feedback.claimId());

    try {
      var request = new HITLFeedbackRequest(feedback.claimId(), feedback.feedback());

      var response = httpClient
        .POST("/claims/" + feedback.claimId() + "/hitl-feedback")
        .withRequestBody(request)
        .invoke();

      if (response.status().isSuccess()) {
        logger.info("HITL feedback for claim {} successfully submitted to AI Orchestrator",
          feedback.claimId());
      } else {
        logger.error("AI Orchestrator rejected HITL feedback for claim {}: HTTP {}",
          feedback.claimId(), response.status().intValue());
        throw new RuntimeException("AI Orchestrator rejected feedback " + feedback.claimId());
      }

    } catch (Exception e) {
      logger.error("Exception while submitting HITL feedback for claim {} to AI Orchestrator",
        feedback.claimId(), e);
      throw e;
    }
  }

  /**
   * Request record for HITL feedback
   */
  private record HITLFeedbackRequest(
    String claimId,
    String feedback
  ) {
  }
}
