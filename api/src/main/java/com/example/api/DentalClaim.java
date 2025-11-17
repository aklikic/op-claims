package com.example.api;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * Main record representing a complete dental insurance claim
 */
public record DentalClaim(
    @JsonProperty("claim_metadata") ClaimMetadata claimMetadata,
    @JsonProperty("patient") Patient patient,
    @JsonProperty("policyholder") Policyholder policyholder,
    @JsonProperty("insurance") Insurance insurance,
    @JsonProperty("provider") Provider provider,
    @JsonProperty("service_details") ServiceDetails serviceDetails,
    @JsonProperty("financial") Financial financial,
    @JsonProperty("clinical_information") ClinicalInformation clinicalInformation,
    @JsonProperty("additional_information") AdditionalInformation additionalInformation,
    @JsonProperty("signatures") Signatures signatures,
    @JsonProperty("supporting_documents") SupportingDocuments supportingDocuments,
    @JsonProperty("data_quality") DataQuality dataQuality
) {
    
    /**
     * Metadata about the claim submission and processing
     */
    public record ClaimMetadata(
        @JsonProperty("claim_number") String claimNumber,
        @JsonProperty("submission_date") LocalDate submissionDate,
        @JsonProperty("extraction_timestamp") ZonedDateTime extractionTimestamp,
        @JsonProperty("document_types_processed") List<String> documentTypesProcessed
    ) {}
    
    /**
     * Patient demographic and contact information
     */
    public record Patient(
        @JsonProperty("name") Name name,
        @JsonProperty("date_of_birth") LocalDate dateOfBirth,
        @JsonProperty("patient_id") String patientId,
        @JsonProperty("contact") Contact contact,
        @JsonProperty("relationship_to_policyholder") String relationshipToPolicyholder
    ) {}
    
    /**
     * Policyholder information (may be same as patient)
     */
    public record Policyholder(
        @JsonProperty("name") Name name,
        @JsonProperty("date_of_birth") LocalDate dateOfBirth,
        @JsonProperty("relationship_to_patient") String relationshipToPatient,
        @JsonProperty("is_same_as_patient") Boolean isSameAsPatient
    ) {}
    
    /**
     * Person's name broken into components
     */
    public record Name(
        @JsonProperty("first") String first,
        @JsonProperty("middle") String middle,
        @JsonProperty("last") String last,
        @JsonProperty("full") String full
    ) {}
    
    /**
     * Contact information including address
     */
    public record Contact(
        @JsonProperty("address") Address address,
        @JsonProperty("phone") String phone,
        @JsonProperty("email") String email
    ) {}
    
    /**
     * Physical address
     */
    public record Address(
        @JsonProperty("street") String street,
        @JsonProperty("city") String city,
        @JsonProperty("state") String state,
        @JsonProperty("zip") String zip
    ) {}
    
    /**
     * Insurance coverage details
     */
    public record Insurance(
        @JsonProperty("company_name") String companyName,
        @JsonProperty("policy_number") String policyNumber,
        @JsonProperty("group_number") String groupNumber,
        @JsonProperty("employer") String employer,
        @JsonProperty("plan_type") String planType,
        @JsonProperty("effective_date") LocalDate effectiveDate
    ) {}
    
    /**
     * Dental provider information
     */
    public record Provider(
        @JsonProperty("name") String name,
        @JsonProperty("credentials") String credentials,
        @JsonProperty("practice_name") String practiceName,
        @JsonProperty("npi") String npi,
        @JsonProperty("tax_id") String taxId,
        @JsonProperty("license_number") String licenseNumber,
        @JsonProperty("contact") Contact contact
    ) {}
    
    /**
     * Details about dental services provided
     */
    public record ServiceDetails(
        @JsonProperty("date_of_service") LocalDate dateOfService,
        @JsonProperty("pre_authorization_number") String preAuthorizationNumber,
        @JsonProperty("procedures") List<Procedure> procedures,
        @JsonProperty("diagnosis") Diagnosis diagnosis
    ) {}
    
    /**
     * Individual dental procedure
     */
    public record Procedure(
        @JsonProperty("cdt_code") String cdtCode,
        @JsonProperty("description") String description,
        @JsonProperty("tooth_number") String toothNumber,
        @JsonProperty("tooth_surface") String toothSurface,
        @JsonProperty("fee") BigDecimal fee,
        @JsonProperty("date_performed") LocalDate datePerformed
    ) {}
    
    /**
     * Medical diagnosis information
     */
    public record Diagnosis(
        @JsonProperty("icd10_code") String icd10Code,
        @JsonProperty("description") String description
    ) {}
    
    /**
     * Financial details and payment information
     */
    public record Financial(
        @JsonProperty("total_charges") BigDecimal totalCharges,
        @JsonProperty("patient_payment") PatientPayment patientPayment,
        @JsonProperty("insurance_claim_amount") BigDecimal insuranceClaimAmount,
        @JsonProperty("insurance_responsibility") BigDecimal insuranceResponsibility,
        @JsonProperty("breakdown") FinancialBreakdown breakdown
    ) {}
    
    /**
     * Patient payment details
     */
    public record PatientPayment(
        @JsonProperty("amount") BigDecimal amount,
        @JsonProperty("payment_method") String paymentMethod,
        @JsonProperty("payment_date") LocalDate paymentDate,
        @JsonProperty("transaction_id") String transactionId,
        @JsonProperty("iban_account_number") String ibanAccountNumber

    ) {}
    
    /**
     * Detailed financial breakdown
     */
    public record FinancialBreakdown(
        @JsonProperty("subtotal") BigDecimal subtotal,
        @JsonProperty("tax") BigDecimal tax,
        @JsonProperty("adjustments") BigDecimal adjustments
    ) {}
    
    /**
     * Clinical notes and findings
     */
    public record ClinicalInformation(
        @JsonProperty("chief_complaint") String chiefComplaint,
        @JsonProperty("examination_findings") String examinationFindings,
        @JsonProperty("diagnosis_details") String diagnosisDetails,
        @JsonProperty("treatment_notes") String treatmentNotes,
        @JsonProperty("radiographic_findings") String radiographicFindings,
        @JsonProperty("post_operative_instructions") String postOperativeInstructions
    ) {}
    
    /**
     * Additional claim information and flags
     */
    public record AdditionalInformation(
        @JsonProperty("accident_related") Boolean accidentRelated,
        @JsonProperty("work_related") Boolean workRelated,
        @JsonProperty("other_insurance") Boolean otherInsurance,
        @JsonProperty("prior_treatment") Boolean priorTreatment,
        @JsonProperty("remarks") String remarks
    ) {}
    
    /**
     * Signature information and authorization
     */
    public record Signatures(
        @JsonProperty("patient_signature_date") LocalDate patientSignatureDate,
        @JsonProperty("provider_signature_date") LocalDate providerSignatureDate,
        @JsonProperty("authorization_statement") String authorizationStatement
    ) {}
    
    /**
     * Information about supporting documentation
     */
    public record SupportingDocuments(
        @JsonProperty("receipt_number") String receiptNumber,
        @JsonProperty("has_xrays") Boolean hasXrays,
        @JsonProperty("has_preauthorization") Boolean hasPreauthorization,
        @JsonProperty("has_clinical_notes") Boolean hasClinicalNotes,
        @JsonProperty("additional_attachments") List<String> additionalAttachments
    ) {}
    
    /**
     * Data quality metrics and validation information
     */
    public record DataQuality(
        @JsonProperty("completeness_score") Integer completenessScore,
        @JsonProperty("missing_required_fields") List<String> missingRequiredFields,
        @JsonProperty("ocr_confidence_notes") String ocrConfidenceNotes,
        @JsonProperty("warnings") List<String> warnings
    ) {}
}
