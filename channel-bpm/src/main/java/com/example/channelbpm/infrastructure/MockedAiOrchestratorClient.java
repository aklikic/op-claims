package com.example.channelbpm.infrastructure;

import com.example.api.DentalClaim;
import com.example.channelbpm.application.AiOrchestratorClient;
import com.example.channelbpm.domain.HITLFeedback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MockedAiOrchestratorClient implements AiOrchestratorClient {

  private static final Logger log = LoggerFactory.getLogger(MockedAiOrchestratorClient.class);

  @Override
  public void submitClaim(String claimId, DentalClaim dentalClaim) {
    log.info("Claim submitted {}", claimId);
  }

  @Override
  public void submitFeedback(HITLFeedback feedback) {
    log.info("Feedback submitted {}", feedback);
  }
}
