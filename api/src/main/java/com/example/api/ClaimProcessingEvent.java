package com.example.api;

public sealed interface ClaimProcessingEvent {

  record ClaimProcessingStateUpdated(String claimId, String newStatus) implements ClaimProcessingEvent {
  }

  record HITLFeedbackRequired(String claimId, String question) implements ClaimProcessingEvent {
  }
}
