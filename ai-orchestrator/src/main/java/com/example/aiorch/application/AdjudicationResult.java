package com.example.aiorch.application;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

/**
 * Structured result from adjudication process for computing payable amounts
 */
public record AdjudicationResult(
    @JsonProperty("adjudication_status") AdjudicationStatus adjudicationStatus,
    @JsonProperty("claim_number") String claimNumber,
    @JsonProperty("payment_calculation") PaymentCalculation paymentCalculation,
    @JsonProperty("benefit_analysis") BenefitAnalysis benefitAnalysis,
    @JsonProperty("deductions_and_adjustments") DeductionsAndAdjustments deductionsAndAdjustments,
    @JsonProperty("recommended_action") RecommendedAction recommendedAction,
    @JsonProperty("notes") String notes
) {

    public enum AdjudicationStatus {
        APPROVED_FOR_PAYMENT,
        PARTIAL_PAYMENT,
        PAYMENT_DENIED,
        REQUIRES_MANUAL_REVIEW
    }

    public enum RecommendedAction {
        PROCESS_PAYMENT,
        PARTIAL_PAYMENT_APPROVAL,
        DENY_PAYMENT,
        MANUAL_ADJUDICATION,
        REQUEST_CLARIFICATION
    }

    /**
     * Detailed payment calculation breakdown
     */
    public record PaymentCalculation(
        @JsonProperty("total_submitted") BigDecimal totalSubmitted,
        @JsonProperty("total_approved") BigDecimal totalApproved,
        @JsonProperty("total_denied") BigDecimal totalDenied,
        @JsonProperty("patient_responsibility") BigDecimal patientResponsibility,
        @JsonProperty("insurance_payment") BigDecimal insurancePayment,
        @JsonProperty("procedure_calculations") List<ProcedureCalculation> procedureCalculations
    ) {}

    /**
     * Individual procedure payment calculation
     */
    public record ProcedureCalculation(
        @JsonProperty("procedure_code") String procedureCode,
        @JsonProperty("submitted_amount") BigDecimal submittedAmount,
        @JsonProperty("allowable_amount") BigDecimal allowableAmount,
        @JsonProperty("coverage_percentage") Integer coveragePercentage,
        @JsonProperty("covered_amount") BigDecimal coveredAmount,
        @JsonProperty("patient_portion") BigDecimal patientPortion,
        @JsonProperty("denial_reason") String denialReason
    ) {}

    /**
     * Benefit analysis and utilization
     */
    public record BenefitAnalysis(
        @JsonProperty("annual_maximum") BigDecimal annualMaximum,
        @JsonProperty("annual_used_to_date") BigDecimal annualUsedToDate,
        @JsonProperty("annual_remaining") BigDecimal annualRemaining,
        @JsonProperty("deductible_amount") BigDecimal deductibleAmount,
        @JsonProperty("deductible_met") BigDecimal deductibleMet,
        @JsonProperty("deductible_remaining") BigDecimal deductibleRemaining,
        @JsonProperty("benefit_limitations") List<BenefitLimitation> benefitLimitations
    ) {}

    /**
     * Benefit limitations and frequency restrictions
     */
    public record BenefitLimitation(
        @JsonProperty("procedure_code") String procedureCode,
        @JsonProperty("limitation_type") LimitationType limitationType,
        @JsonProperty("frequency_limit") String frequencyLimit,
        @JsonProperty("last_service_date") String lastServiceDate,
        @JsonProperty("days_until_next_eligible") Integer daysUntilNextEligible,
        @JsonProperty("impact") String impact
    ) {
        public enum LimitationType {
            FREQUENCY_LIMIT,
            AGE_LIMIT,
            ANNUAL_LIMIT,
            LIFETIME_LIMIT,
            WAITING_PERIOD
        }
    }

    /**
     * Deductions, adjustments, and coordination of benefits
     */
    public record DeductionsAndAdjustments(
        @JsonProperty("deductible_applied") BigDecimal deductibleApplied,
        @JsonProperty("copayment_applied") BigDecimal copaymentApplied,
        @JsonProperty("coordination_of_benefits") CoordinationOfBenefits coordinationOfBenefits,
        @JsonProperty("other_adjustments") List<Adjustment> otherAdjustments
    ) {}

    /**
     * Coordination of benefits with other insurance
     */
    public record CoordinationOfBenefits(
        @JsonProperty("has_other_insurance") boolean hasOtherInsurance,
        @JsonProperty("primary_payer") String primaryPayer,
        @JsonProperty("secondary_payer") String secondaryPayer,
        @JsonProperty("other_insurance_paid") BigDecimal otherInsurancePaid,
        @JsonProperty("remaining_liability") BigDecimal remainingLiability
    ) {}

    /**
     * Other adjustments and modifications
     */
    public record Adjustment(
        @JsonProperty("adjustment_type") AdjustmentType adjustmentType,
        @JsonProperty("amount") BigDecimal amount,
        @JsonProperty("reason") String reason,
        @JsonProperty("code") String code
    ) {
        public enum AdjustmentType {
            DISCOUNT,
            PENALTY,
            LATE_SUBMISSION,
            DUPLICATE_REDUCTION,
            PROVIDER_ADJUSTMENT,
            NETWORK_DISCOUNT
        }
    }

    /**
     * Creates a failed adjudication result for error cases
     */
    public static AdjudicationResult createFailedResult(String claimNumber, String errorMessage) {
        return new AdjudicationResult(
            AdjudicationStatus.PAYMENT_DENIED,
            claimNumber,
            new PaymentCalculation(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, List.of()),
            new BenefitAnalysis(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, List.of()),
            new DeductionsAndAdjustments(BigDecimal.ZERO, BigDecimal.ZERO,
                new CoordinationOfBenefits(false, "", "", BigDecimal.ZERO, BigDecimal.ZERO), List.of()),
            RecommendedAction.DENY_PAYMENT,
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
            new PaymentCalculation(
                BigDecimal.valueOf(150.00),
                BigDecimal.valueOf(120.00),
                BigDecimal.ZERO,
                BigDecimal.valueOf(30.00),
                BigDecimal.valueOf(120.00),
                List.of(
                    new ProcedureCalculation(
                        "D2391",
                        BigDecimal.valueOf(150.00),
                        BigDecimal.valueOf(150.00),
                        80,
                        BigDecimal.valueOf(120.00),
                        BigDecimal.valueOf(30.00),
                        null
                    )
                )
            ),
            new BenefitAnalysis(
                BigDecimal.valueOf(1500.00),
                BigDecimal.valueOf(380.00),
                BigDecimal.valueOf(1120.00),
                BigDecimal.valueOf(50.00),
                BigDecimal.valueOf(50.00),
                BigDecimal.ZERO,
                List.of()
            ),
            new DeductionsAndAdjustments(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new CoordinationOfBenefits(false, "", "", BigDecimal.ZERO, BigDecimal.ZERO),
                List.of()
            ),
            RecommendedAction.PROCESS_PAYMENT,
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
            new PaymentCalculation(
                BigDecimal.valueOf(2000.00),
                BigDecimal.valueOf(1200.00),
                BigDecimal.valueOf(800.00),
                BigDecimal.valueOf(300.00),
                BigDecimal.valueOf(1200.00),
                List.of(
                    new ProcedureCalculation(
                        "D6240",
                        BigDecimal.valueOf(2000.00),
                        BigDecimal.valueOf(1500.00),
                        80,
                        BigDecimal.valueOf(1200.00),
                        BigDecimal.valueOf(300.00),
                        "Exceeds annual maximum"
                    )
                )
            ),
            new BenefitAnalysis(
                BigDecimal.valueOf(1500.00),
                BigDecimal.valueOf(300.00),
                BigDecimal.valueOf(1200.00),
                BigDecimal.valueOf(100.00),
                BigDecimal.valueOf(100.00),
                BigDecimal.ZERO,
                List.of(
                    new BenefitLimitation(
                        "D6240",
                        BenefitLimitation.LimitationType.ANNUAL_LIMIT,
                        "$1,500 annual maximum",
                        null,
                        null,
                        "Payment limited by annual maximum"
                    )
                )
            ),
            new DeductionsAndAdjustments(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new CoordinationOfBenefits(false, "", "", BigDecimal.ZERO, BigDecimal.ZERO),
                List.of()
            ),
            RecommendedAction.PARTIAL_PAYMENT_APPROVAL,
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
            new PaymentCalculation(
                BigDecimal.valueOf(300.00),
                BigDecimal.ZERO,
                BigDecimal.valueOf(300.00),
                BigDecimal.valueOf(300.00),
                BigDecimal.ZERO,
                List.of(
                    new ProcedureCalculation(
                        "D1110",
                        BigDecimal.valueOf(300.00),
                        BigDecimal.valueOf(100.00),
                        100,
                        BigDecimal.ZERO,
                        BigDecimal.valueOf(300.00),
                        "Frequency limit exceeded - cleaning performed 2 months ago"
                    )
                )
            ),
            new BenefitAnalysis(
                BigDecimal.valueOf(1500.00),
                BigDecimal.valueOf(200.00),
                BigDecimal.valueOf(1300.00),
                BigDecimal.valueOf(50.00),
                BigDecimal.valueOf(25.00),
                BigDecimal.valueOf(25.00),
                List.of(
                    new BenefitLimitation(
                        "D1110",
                        BenefitLimitation.LimitationType.FREQUENCY_LIMIT,
                        "2 cleanings per year",
                        "2024-09-15",
                        90,
                        "Service denied due to frequency limitation"
                    )
                )
            ),
            new DeductionsAndAdjustments(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new CoordinationOfBenefits(false, "", "", BigDecimal.ZERO, BigDecimal.ZERO),
                List.of()
            ),
            RecommendedAction.DENY_PAYMENT,
            "Payment denied. Frequency limit exceeded for preventive cleaning. Next eligible service date: 2024-12-15"
        );
    }
}