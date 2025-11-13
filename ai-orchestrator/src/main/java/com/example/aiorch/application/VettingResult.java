package com.example.aiorch.application;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

/**
 * Structured result from vetting process containing validation results and recommendations
 */
public record VettingResult(
    @JsonProperty("overall_status") VettingStatus overallStatus,
    @JsonProperty("claim_number") String claimNumber,
    @JsonProperty("business_rules_validation") BusinessRulesValidation businessRulesValidation,
    @JsonProperty("benefit_schedule_validation") BenefitScheduleValidation benefitScheduleValidation,
    @JsonProperty("recommended_action") RecommendedAction recommendedAction,
    @JsonProperty("notes") String notes
) {

    public enum VettingStatus {
        APPROVED,
        REQUIRES_REVIEW,
        REJECTED
    }

    public enum RecommendedAction {
        AUTO_APPROVE,
        MANUAL_REVIEW,
        REQUEST_ADDITIONAL_INFO,
        DENY_CLAIM
    }

    /**
     * Results of business rules validation
     */
    public record BusinessRulesValidation(
        @JsonProperty("all_rules_passed") boolean allRulesPassed,
        @JsonProperty("rule_violations") List<RuleViolation> ruleViolations,
        @JsonProperty("rules_checked") List<String> rulesChecked
    ) {}

    /**
     * Individual business rule violation
     */
    public record RuleViolation(
        @JsonProperty("rule_name") String ruleName,
        @JsonProperty("severity") Severity severity,
        @JsonProperty("description") String description,
        @JsonProperty("field_affected") String fieldAffected,
        @JsonProperty("expected_value") String expectedValue,
        @JsonProperty("actual_value") String actualValue
    ) {
        public enum Severity {
            WARNING,
            ERROR,
            CRITICAL
        }
    }

    /**
     * Results of benefit schedule validation
     */
    public record BenefitScheduleValidation(
        @JsonProperty("coverage_valid") boolean coverageValid,
        @JsonProperty("coverage_issues") List<CoverageIssue> coverageIssues,
        @JsonProperty("estimated_coverage") EstimatedCoverage estimatedCoverage
    ) {}

    /**
     * Issues with benefit coverage
     */
    public record CoverageIssue(
        @JsonProperty("procedure_code") String procedureCode,
        @JsonProperty("issue_type") IssueType issueType,
        @JsonProperty("description") String description,
        @JsonProperty("impact") String impact
    ) {
        public enum IssueType {
            NOT_COVERED,
            EXCEEDS_ANNUAL_MAXIMUM,
            FREQUENCY_LIMIT_EXCEEDED,
            REQUIRES_PREAUTHORIZATION,
            WAITING_PERIOD_NOT_MET
        }
    }

    /**
     * Estimated coverage amounts
     */
    public record EstimatedCoverage(
        @JsonProperty("total_submitted") BigDecimal totalSubmitted,
        @JsonProperty("estimated_covered_amount") BigDecimal estimatedCoveredAmount,
        @JsonProperty("estimated_patient_responsibility") BigDecimal estimatedPatientResponsibility,
        @JsonProperty("coverage_percentage") Integer coveragePercentage
    ) {}

    /**
     * Creates a failed vetting result for error cases
     */
    public static VettingResult createFailedResult(String claimNumber, String errorMessage) {
        return new VettingResult(
            VettingStatus.REJECTED,
            claimNumber,
            new BusinessRulesValidation(false, List.of(), List.of()),
            new BenefitScheduleValidation(false, List.of(),
                new EstimatedCoverage(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, 0)),
            RecommendedAction.DENY_CLAIM,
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
            new BusinessRulesValidation(
                true,
                List.of(),
                List.of("Service Date Validation", "Provider NPI Validation")
            ),
            new BenefitScheduleValidation(
                true,
                List.of(),
                new EstimatedCoverage(
                    BigDecimal.valueOf(150.00),
                    BigDecimal.valueOf(120.00),
                    BigDecimal.valueOf(30.00),
                    80
                )
            ),
            RecommendedAction.AUTO_APPROVE,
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
            new BusinessRulesValidation(
                false,
                List.of(
                    new RuleViolation(
                        "Service Date Validation",
                        RuleViolation.Severity.ERROR,
                        "Service date is more than 365 days old",
                        "service_details.date_of_service",
                        "Within 365 days",
                        "400+ days ago"
                    )
                ),
                List.of("Service Date Validation", "Provider NPI Validation")
            ),
            new BenefitScheduleValidation(
                false,
                List.of(
                    new CoverageIssue(
                        "D6240",
                        CoverageIssue.IssueType.EXCEEDS_ANNUAL_MAXIMUM,
                        "Total charges exceed annual maximum",
                        "Reduced coverage applies"
                    )
                ),
                new EstimatedCoverage(
                    BigDecimal.valueOf(1800.00),
                    BigDecimal.valueOf(1200.00),
                    BigDecimal.valueOf(600.00),
                    67
                )
            ),
            RecommendedAction.MANUAL_REVIEW,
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
            new BusinessRulesValidation(
                false,
                List.of(
                    new RuleViolation(
                        "Provider NPI Validation",
                        RuleViolation.Severity.CRITICAL,
                        "Invalid NPI format - not 10 digits",
                        "provider.npi",
                        "10 digit numeric NPI",
                        "123ABC789"
                    )
                ),
                List.of("Service Date Validation", "Provider NPI Validation")
            ),
            new BenefitScheduleValidation(
                false,
                List.of(
                    new CoverageIssue(
                        "D9999",
                        CoverageIssue.IssueType.NOT_COVERED,
                        "Procedure not covered by plan",
                        "Claim cannot be processed"
                    )
                ),
                new EstimatedCoverage(
                    BigDecimal.valueOf(850.00),
                    BigDecimal.ZERO,
                    BigDecimal.valueOf(850.00),
                    0
                )
            ),
            RecommendedAction.DENY_CLAIM,
            "Critical NPI validation failure and uncovered procedure. Claim denied."
        );
    }
}