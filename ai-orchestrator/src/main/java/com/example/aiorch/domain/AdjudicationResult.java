package com.example.aiorch.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

/**
 * Structured result from adjudication process for computing payable amounts
 */
public record AdjudicationResult(
    AdjudicationStatus adjudicationStatus,
    String claimNumber,
    String notes
) {

    public enum AdjudicationStatus {
        APPROVED_FOR_PAYMENT,
        PARTIAL_PAYMENT,
        PAYMENT_DENIED,
        REQUIRES_REVIEW,
        FAILED
    }



    /**
     * Creates a failed adjudication result for error cases
     */
    public static AdjudicationResult createFailedResult(String claimNumber, String errorMessage) {
        return new AdjudicationResult(
            AdjudicationStatus.FAILED,
            claimNumber,
            "ERROR: " + errorMessage
        );
    }

    /**
     * Creates a sample approved adjudication result for testing
     */
    public static AdjudicationResult createSampleApproved(String claimNumber) {
        return new AdjudicationResult(
            AdjudicationStatus.APPROVED_FOR_PAYMENT,
            claimNumber,
            "Claim approved for full payment. Deductible already met. Payment amount: $120.00"
        );
    }

    /**
     * Creates a sample partial payment adjudication result for testing
     */
    public static AdjudicationResult createSamplePartialPayment(String claimNumber) {
        return new AdjudicationResult(
            AdjudicationStatus.PARTIAL_PAYMENT,
            claimNumber,

            "Partial payment approved. Annual maximum limit reached. Payment amount: $1,200.00"
        );
    }

    /**
     * Creates a sample denied adjudication result for testing
     */
    public static AdjudicationResult createSampleDenied(String claimNumber) {
        return new AdjudicationResult(
            AdjudicationStatus.PAYMENT_DENIED,
            claimNumber,

            "Payment denied. Frequency limit exceeded for preventive cleaning. Next eligible service date: 2024-12-15"
        );
    }

    /**
     * Creates a sample adjudication result that requires manual review for testing
     */
    public static AdjudicationResult createSampleRequiresManualReview(String claimNumber) {
        return new AdjudicationResult(
            AdjudicationStatus.REQUIRES_REVIEW,
            claimNumber,

            "Manual review required. High-value procedure ($2,500) exceeds automated approval threshold. Requires senior adjudicator assessment."
        );
    }
}