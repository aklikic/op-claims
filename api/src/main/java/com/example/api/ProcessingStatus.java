package com.example.api;

/**
 * Represents the current status of claim processing
 */
public enum ProcessingStatus {
  /**
   * Initial status - claim submitted but not yet sent to AI Orchestrator
   */
  SUBMITTED,

  /**
   * Claim sent to AI Orchestrator and awaiting response
   */
  SCREENING,
    VETTING,
    ADJUDICATION,

  /**
   * AI Orchestrator has paused processing and requires human review
   */
  HITL_REQUIRED,

  /**
   * HITL feedback has been submitted and awaiting AI Orchestrator response
   */
  HITL_SUBMITTED,

  /**
   * Claim processing completed successfully
   */
  COMPLETED,

  /**
   * Claim processing failed
   */
  FAILED
}