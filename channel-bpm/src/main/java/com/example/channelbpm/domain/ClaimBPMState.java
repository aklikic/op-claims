package com.example.channelbpm.domain;

import com.example.api.DentalClaim;
import com.example.api.ProcessingStatus;

import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * State record for the ClaimBPM workflow, tracking claim processing status
 */
public record ClaimBPMState(
  String claimId,
  DentalClaim claimForm,
  ProcessingStatus status,
  ZonedDateTime submittedAt,
  ZonedDateTime lastUpdated,
  Optional<String> currentStage,
  List<StatusUpdate> statusHistory,
  Optional<HITLRequest> activeHITLRequest,
  Optional<String> errorMessage
) {

  /**
   * Creates initial state when claim is first submitted
   */
  public static ClaimBPMState createNew(String claimId, DentalClaim claimForm) {
    ZonedDateTime now = ZonedDateTime.now();
    return new ClaimBPMState(
      claimId,
      claimForm,
      null,
      now,
      now,
      Optional.empty(),
      new ArrayList<>(),
      Optional.empty(),
      Optional.empty()
    ).withStatus(ProcessingStatus.SUBMITTED);
  }

  /**
   * Updates the status and adds to history
   */
  public ClaimBPMState withStatus(ProcessingStatus newStatus) {
    List<StatusUpdate> newHistory = new ArrayList<>(statusHistory);
    newHistory.add(new StatusUpdate(ZonedDateTime.now(), newStatus));

    return new ClaimBPMState(
      claimId,
      claimForm,
      newStatus,
      submittedAt,
      ZonedDateTime.now(),
      currentStage,
      newHistory,
      activeHITLRequest,
      errorMessage
    );
  }

  /**
   * Updates the current processing stage
   */
  public ClaimBPMState withStage(String stage) {
    return new ClaimBPMState(
      claimId,
      claimForm,
      status,
      submittedAt,
      ZonedDateTime.now(),
      Optional.of(stage),
      statusHistory,
      activeHITLRequest,
      errorMessage
    );
  }

  /**
   * Sets an active HITL request
   */
  public ClaimBPMState withHITLRequest(HITLRequest request) {
    return new ClaimBPMState(
      claimId,
      claimForm,
      status,
      submittedAt,
      ZonedDateTime.now(),
      currentStage,
      statusHistory,
      Optional.of(request),
      errorMessage
    ).withStatus(ProcessingStatus.HITL_REQUIRED);
  }

  /**
   * Clears the active HITL request after feedback is submitted
   */
  public ClaimBPMState withoutHITLRequest() {
    return new ClaimBPMState(
      claimId,
      claimForm,
      status,
      submittedAt,
      ZonedDateTime.now(),
      currentStage,
      statusHistory,
      Optional.empty(),
      errorMessage
    );
  }

  /**
   * Sets an error message
   */
  public ClaimBPMState withError(String error) {
    return new ClaimBPMState(
      claimId,
      claimForm,
      ProcessingStatus.FAILED,
      submittedAt,
      ZonedDateTime.now(),
      currentStage,
      statusHistory,
      activeHITLRequest,
      Optional.of(error)
    );
  }

  /**
   * Record for tracking status updates over time
   */
  public record StatusUpdate(
    ZonedDateTime timestamp,
    ProcessingStatus status
  ) {
  }

  /**
   * Record representing a request for human-in-the-loop intervention
   */
  public record HITLRequest(
    String question,
    ZonedDateTime requestedAt
  ) {
  }
}