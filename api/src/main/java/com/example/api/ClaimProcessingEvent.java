package com.example.api;

public sealed interface ClaimProcessingEvent {

  record ClaimProcessingStateUpdated(String claimId, ProcessingStatus newStatus) implements ClaimProcessingEvent {
  }

  record HITLFeedbackRequired(String claimId, String question) implements ClaimProcessingEvent {
  }
}
