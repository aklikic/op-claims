package com.example.channelbpm.domain;

import java.time.ZonedDateTime;

/**
 * Represents feedback from a human reviewer in response to an HITL request
 */
public record HITLFeedback(
  String claimId,
  String feedback,
  ZonedDateTime submittedAt
) {

  /**
   * Creates new HITL feedback
   */
  public static HITLFeedback create(String claimId, String feedback) {
    return new HITLFeedback(
      claimId,
      feedback,
      ZonedDateTime.now()
    );
  }

  /**
   * Validates that the feedback has required information
   */
  public boolean isValid() {
    return claimId != null && !claimId.isBlank() &&
      feedback != null && !feedback.isBlank();
  }
}