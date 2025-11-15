package com.example.aiorch.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

/**
 * Structured result from vetting process containing validation results and recommendations
 */
public record VettingResult(
    VettingStatus overallStatus,
    String claimNumber,
    String notes
) {

    public enum VettingStatus {
        APPROVED,
        REQUIRES_REVIEW,
        REJECTED,
        FAILED
    }


    /**
     * Creates a failed vetting result for error cases
     */
    public static VettingResult createFailedResult(String claimNumber, String errorMessage) {
        return new VettingResult(
            VettingStatus.FAILED,
            claimNumber,
            "ERROR: " + errorMessage
        );
    }

    /**
     * Creates a sample approved vetting result for testing
     */
    public static VettingResult createSampleApproved(String claimNumber) {
        return new VettingResult(
            VettingStatus.APPROVED,
            claimNumber,
            "All validations passed. Claim approved for processing."
        );
    }

    /**
     * Creates a sample vetting result requiring review for testing
     */
    public static VettingResult createSampleRequiresReview(String claimNumber) {
        return new VettingResult(
            VettingStatus.REQUIRES_REVIEW,
            claimNumber,
            "Service date violation and annual maximum exceeded. Manual review required."
        );
    }

    /**
     * Creates a sample rejected vetting result for testing
     */
    public static VettingResult createSampleRejected(String claimNumber) {
        return new VettingResult(
            VettingStatus.REJECTED,
            claimNumber,
            "Critical NPI validation failure and uncovered procedure. Claim denied."
        );
    }
}