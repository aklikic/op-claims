package com.example.channelbpm.application;

import com.example.api.DentalClaim;
import com.example.channelbpm.domain.HITLFeedback;

public interface AiOrchestratorClient {

  void submitClaim(String claimId, DentalClaim dentalClaim);

  void submitFeedback(HITLFeedback feedback);
}
