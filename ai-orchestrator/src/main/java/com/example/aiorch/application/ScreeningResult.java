package com.example.aiorch.application;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Structured result from screening process for validating claim type and completeness
 */
public record ScreeningResult(
    @JsonProperty("screening_status") ScreeningStatus screeningStatus,
    @JsonProperty("claim_number") String claimNumber,
    @JsonProperty("claim_type_validation") ClaimTypeValidation claimTypeValidation,
    @JsonProperty("completeness_validation") CompletenessValidation completenessValidation,
    @JsonProperty("recommended_action") RecommendedAction recommendedAction,
    @JsonProperty("notes") String notes
) {

    public enum ScreeningStatus {
        PASSED,
        REQUIRES_ATTENTION,
        FAILED
    }

    public enum RecommendedAction {
        PROCEED_TO_VETTING,
        REQUEST_ADDITIONAL_INFO,
        RETURN_TO_SUBMITTER,
        REJECT_CLAIM
    }

    /**
     * Results of claim type validation
     */
    public record ClaimTypeValidation(
        @JsonProperty("is_valid_claim_type") boolean isValidClaimType,
        @JsonProperty("identified_claim_type") String identifiedClaimType,
        @JsonProperty("supported_claim_types") List<String> supportedClaimTypes,
        @JsonProperty("type_issues") List<TypeIssue> typeIssues
    ) {}

    /**
     * Issues with claim type
     */
    public record TypeIssue(
        @JsonProperty("issue_type") TypeIssueType issueType,
        @JsonProperty("description") String description,
        @JsonProperty("field_affected") String fieldAffected
    ) {
        public enum TypeIssueType {
            UNSUPPORTED_CLAIM_TYPE,
            MISSING_CLAIM_TYPE_INDICATOR,
            CONFLICTING_CLAIM_TYPE_INDICATORS,
            INVALID_PROCEDURE_FOR_CLAIM_TYPE
        }
    }

    /**
     * Results of completeness validation
     */
    public record CompletenessValidation(
        @JsonProperty("is_complete") boolean isComplete,
        @JsonProperty("completeness_score") Integer completenessScore,
        @JsonProperty("missing_required_fields") List<MissingField> missingRequiredFields,
        @JsonProperty("incomplete_sections") List<String> incompleteSections
    ) {}

    /**
     * Missing required field information
     */
    public record MissingField(
        @JsonProperty("field_name") String fieldName,
        @JsonProperty("field_section") String fieldSection,
        @JsonProperty("severity") FieldSeverity severity,
        @JsonProperty("description") String description
    ) {
        public enum FieldSeverity {
            CRITICAL,
            REQUIRED,
            RECOMMENDED
        }
    }

    /**
     * Creates a failed screening result for error cases
     */
    public static ScreeningResult createFailedResult(String claimNumber, String errorMessage) {
        return new ScreeningResult(
            ScreeningStatus.FAILED,
            claimNumber,
            new ClaimTypeValidation(false, "UNKNOWN", List.of(), List.of()),
            new CompletenessValidation(false, 0, List.of(), List.of()),
            RecommendedAction.REJECT_CLAIM,
            "ERROR: " + errorMessage
        );
    }

    /**
     * Creates a sample passed screening result for testing
     */
    public static ScreeningResult createSamplePassed(String claimNumber) {
        return new ScreeningResult(
            ScreeningStatus.PASSED,
            claimNumber,
            new ClaimTypeValidation(
                true,
                "DENTAL_OUTPATIENT",
                List.of("DENTAL_OUTPATIENT", "DENTAL_ORTHODONTIC", "DENTAL_EMERGENCY"),
                List.of()
            ),
            new CompletenessValidation(
                true,
                95,
                List.of(),
                List.of()
            ),
            RecommendedAction.PROCEED_TO_VETTING,
            "Claim type valid and all required fields complete. Ready for vetting process."
        );
    }

    /**
     * Creates a sample screening result requiring attention for testing
     */
    public static ScreeningResult createSampleRequiresAttention(String claimNumber) {
        return new ScreeningResult(
            ScreeningStatus.REQUIRES_ATTENTION,
            claimNumber,
            new ClaimTypeValidation(
                true,
                "DENTAL_OUTPATIENT",
                List.of("DENTAL_OUTPATIENT", "DENTAL_ORTHODONTIC", "DENTAL_EMERGENCY"),
                List.of()
            ),
            new CompletenessValidation(
                false,
                75,
                List.of(
                    new MissingField(
                        "provider.license_number",
                        "provider",
                        MissingField.FieldSeverity.REQUIRED,
                        "Provider license number is required for claim processing"
                    ),
                    new MissingField(
                        "patient.contact.phone",
                        "patient",
                        MissingField.FieldSeverity.RECOMMENDED,
                        "Patient phone number recommended for follow-up"
                    )
                ),
                List.of("provider", "patient_contact")
            ),
            RecommendedAction.REQUEST_ADDITIONAL_INFO,
            "Claim type valid but missing required provider information. Additional details needed."
        );
    }

    /**
     * Creates a sample failed screening result for testing
     */
    public static ScreeningResult createSampleFailed(String claimNumber) {
        return new ScreeningResult(
            ScreeningStatus.FAILED,
            claimNumber,
            new ClaimTypeValidation(
                false,
                "MEDICAL_INPATIENT",
                List.of("DENTAL_OUTPATIENT", "DENTAL_ORTHODONTIC", "DENTAL_EMERGENCY"),
                List.of(
                    new TypeIssue(
                        TypeIssue.TypeIssueType.UNSUPPORTED_CLAIM_TYPE,
                        "Medical inpatient claims not supported by dental processing system",
                        "claim_metadata.claim_type"
                    )
                )
            ),
            new CompletenessValidation(
                false,
                30,
                List.of(
                    new MissingField(
                        "service_details.procedures",
                        "service_details",
                        MissingField.FieldSeverity.CRITICAL,
                        "No procedures specified in claim"
                    ),
                    new MissingField(
                        "provider.npi",
                        "provider",
                        MissingField.FieldSeverity.CRITICAL,
                        "Provider NPI is required"
                    )
                ),
                List.of("service_details", "provider", "financial")
            ),
            RecommendedAction.RETURN_TO_SUBMITTER,
            "Unsupported claim type and critical missing information. Claim cannot be processed."
        );
    }
}