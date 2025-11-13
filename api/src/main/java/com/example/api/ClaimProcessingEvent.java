package com.example.api;

public sealed interface ClaimProcessingEvent {

  record ClaimProcessingStateUpdated(String claimId, ProcessingState newState) implements ClaimProcessingEvent {
  }

  record HITLFeedbackRequired(String claimId, String question) implements ClaimProcessingEvent {
  }
}
