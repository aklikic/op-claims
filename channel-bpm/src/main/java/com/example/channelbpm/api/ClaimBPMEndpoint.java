package com.example.channelbpm.api;

import akka.javasdk.JsonSupport;
import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.Get;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.annotations.http.Post;
import akka.javasdk.client.ComponentClient;
import akka.javasdk.http.AbstractHttpEndpoint;
import akka.util.ByteString;
import com.example.api.DentalClaim;
import com.example.channelbpm.application.ClaimBPMWorkflow;
import com.example.channelbpm.domain.HITLFeedback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * HTTP endpoint that provides the UI interface for the BPM mock.
 * Handles claim submissions, status queries, and HITL feedback.
 */
@HttpEndpoint("/bpm/claims")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class ClaimBPMEndpoint extends AbstractHttpEndpoint {

  private static final Logger logger = LoggerFactory.getLogger(ClaimBPMEndpoint.class);

  private final ComponentClient componentClient;

  public ClaimBPMEndpoint(ComponentClient componentClient) {
    this.componentClient = componentClient;
  }

  /**
   * Submits a verified claim form for processing.
   * Creates a new workflow instance for the claim.
   */
  @Post("/{claimId}/submit")
  public SubmitClaimResponse submitClaim(String claimId, DentalClaim claimForm) {
    logger.info("Received claim submission, assigned ID: {}", claimId);

    try {
      String result = componentClient
        .forWorkflow(claimId)
        .method(ClaimBPMWorkflow::start)
        .invoke(claimForm);

      return new SubmitClaimResponse(
        claimId,
        "accepted",
        result
      );
    } catch (Exception e) {
      logger.error("Failed to submit claim", e);
      return new SubmitClaimResponse(
        claimId,
        "error",
        "Failed to submit claim: " + e.getMessage()
      );
    }
  }

  /**
   * Submits a predefined sample claim for testing purposes.
   * Does not require a request body - uses a built-in sample claim.
   */
  @Post("/submit-sample")
  public SubmitClaimResponse submitSampleClaim() {
    String claimId = UUID.randomUUID().toString();
    logger.info("Submitting sample claim with ID: {}", claimId);

    DentalClaim sampleClaim = createSampleClaim();
    DentalClaim updatedClaim = updateClaimId(sampleClaim, claimId);

    try {
      String result = componentClient
        .forWorkflow(claimId)
        .method(ClaimBPMWorkflow::start)
        .invoke(updatedClaim);

      return new SubmitClaimResponse(
        claimId,
        "accepted",
        result
      );
    } catch (Exception e) {
      logger.error("Failed to submit sample claim", e);
      return new SubmitClaimResponse(
        claimId,
        "error",
        "Failed to submit claim: " + e.getMessage()
      );
    }
  }

  /**
   * Submits a predefined sample claim from resources for testing purposes.
   * Generates a claim ID automatically and loads the specified JSON file.
   * Usage: POST /bpm/claims/submit-predefined-sample?json_name=sample_dental_claim.json
   */
  @Post("/submit-predefined-sample/{jsonName}")
  public SubmitClaimResponse submitPredefinedSampleClaim(String jsonName) {
    String claimId = UUID.randomUUID().toString();
//    var jsonName = requestContext().queryParams().getString("json_name").orElse("");
    logger.info("Submitting predefined sample claim with generated ID: {} using JSON file: {}", claimId, jsonName);

    try {
      DentalClaim sampleClaim = loadClaimFromResource(jsonName);
      DentalClaim updatedClaim = updateClaimId(sampleClaim, claimId);

      String result = componentClient
        .forWorkflow(claimId)
        .method(ClaimBPMWorkflow::start)
        .invoke(updatedClaim);

      return new SubmitClaimResponse(
        claimId,
        "accepted",
        result
      );
    } catch (Exception e) {
      logger.error("Failed to submit predefined sample claim from {}", jsonName, e);
      return new SubmitClaimResponse(
        claimId,
        "error",
        "Failed to submit claim: " + e.getMessage()
      );
    }
  }

  /**
   * Loads a DentalClaim from a JSON resource file
   */
  private DentalClaim loadClaimFromResource(String jsonName) throws IOException {
    // Validate the JSON filename for security
    if (!isValidJsonFileName(jsonName)) {
      throw new IllegalArgumentException("Invalid JSON filename: " + jsonName + ". Only sample_dental_claim.json and sample_dental_claim_hitl.json are allowed.");
    }

    // Load from classpath resources
    String resourcePath = "/data/" + jsonName;
    try (InputStream inputStream = getClass().getResourceAsStream(resourcePath)) {
      if (inputStream == null) {
        throw new IOException("Resource not found: " + resourcePath);
      }

      String jsonContent = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
      return JsonSupport.decodeJson(DentalClaim.class, ByteString.fromString(jsonContent));
    }
  }

  /**
   * Validates that the JSON filename is one of the allowed predefined samples
   */
  private boolean isValidJsonFileName(String jsonName) {
    return "sample_dental_claim.json".equals(jsonName) ||
           "sample_dental_claim_hitl.json".equals(jsonName);
  }

  /**
   * Updates the claim ID in a DentalClaim record with the generated UUID
   */
  private DentalClaim updateClaimId(DentalClaim originalClaim, String newClaimId) {
    // Create new ClaimMetadata with updated claim number
    var updatedMetadata = new DentalClaim.ClaimMetadata(
      newClaimId,
      originalClaim.claimMetadata().submissionDate(),
      originalClaim.claimMetadata().extractionTimestamp(),
      originalClaim.claimMetadata().documentTypesProcessed()
    );

    // Return new DentalClaim with updated metadata
    return new DentalClaim(
      updatedMetadata,
      originalClaim.patient(),
      originalClaim.policyholder(),
      originalClaim.insurance(),
      originalClaim.provider(),
      originalClaim.serviceDetails(),
      originalClaim.financial(),
      originalClaim.clinicalInformation(),
      originalClaim.additionalInformation(),
      originalClaim.signatures(),
      originalClaim.supportingDocuments(),
      originalClaim.dataQuality()
    );
  }

  /**
   * Queries the status of a claim by its ID.
   */
  @Get("/{claimId}/status")
  public ClaimBPMWorkflow.ClaimStatusResponse getStatus(String claimId) {
    return componentClient
      .forWorkflow(claimId)
      .method(ClaimBPMWorkflow::getStatus)
      .invoke();
  }

  /**
   * Submits HITL feedback for a claim.
   */
  @Post("/{claimId}/hitl-feedback")
  public HITLFeedbackResponse submitHITLFeedback(String claimId, HITLFeedbackRequest request) {
    logger.info("Received HITL feedback for claim {}", claimId);

    var feedback = HITLFeedback.create(claimId, request.feedback);

    try {
      String result = componentClient
        .forWorkflow(claimId)
        .method(ClaimBPMWorkflow::submitHITLFeedback)
        .invoke(feedback);

      return new HITLFeedbackResponse(
        "accepted",
        result
      );
    } catch (Exception e) {
      logger.error("Failed to submit HITL feedback for claim {}", claimId, e);
      return new HITLFeedbackResponse(
        "error",
        "Failed to submit feedback: " + e.getMessage()
      );
    }
  }

  /**
   * Creates a sample dental claim for testing purposes
   */
  private DentalClaim createSampleClaim() {
    var now = java.time.LocalDate.now();
    var timestamp = java.time.ZonedDateTime.now();

    return new DentalClaim(
      // Claim Metadata
      new DentalClaim.ClaimMetadata(
        "CLM-" + now.getYear() + "-SAMPLE-" + UUID.randomUUID().toString().substring(0, 8),
        now,
        timestamp,
        java.util.List.of("itemized_receipt", "preauthorization_approval", "clinical_treatment_notes")
      ),
      // Patient
      new DentalClaim.Patient(
        new DentalClaim.Name("Sarah", "Michelle", "Johnson", "Sarah Michelle Johnson"),
        java.time.LocalDate.of(1985, 3, 15),
        "DEN123456789",
        new DentalClaim.Contact(
          new DentalClaim.Address("456 Oak Street, Apartment 2B", "Springfield", "IL", "62701"),
          "(555) 234-5678",
          "sarah.johnson@email.com"
        ),
        "Self"
      ),
      // Policyholder
      new DentalClaim.Policyholder(
        new DentalClaim.Name("Sarah", "Michelle", "Johnson", "Sarah Michelle Johnson"),
        java.time.LocalDate.of(1985, 3, 15),
        "Self",
        true
      ),
      // Insurance
      new DentalClaim.Insurance(
        "BlueCross BlueShield Dental",
        "BCBS-987654321",
        "EMP-45678",
        "Springfield General Hospital",
        "PPO Dental Plan",
        java.time.LocalDate.of(2024, 1, 1)
      ),
      // Provider
      new DentalClaim.Provider(
        "Dr. Robert Chen",
        "DDS",
        "Springfield Family Dental Center",
        "1234567890",
        "12-3456789",
        "IL-DDS-98765",
        new DentalClaim.Contact(
          new DentalClaim.Address("789 Main Street, Suite 200", "Springfield", "IL", "62702"),
          "(555) 876-5432",
          null
        )
      ),
      // Service Details
      new DentalClaim.ServiceDetails(
        now.minusDays(1),
        "PA-" + now.getYear() + "-SAMPLE",
        java.util.List.of(
          new DentalClaim.Procedure("D0150", "Comprehensive oral evaluation - new patient",
            null, null, new java.math.BigDecimal("95.00"), now.minusDays(1)),
          new DentalClaim.Procedure("D0274", "Bitewing X-rays - four films",
            null, null, new java.math.BigDecimal("85.00"), now.minusDays(1)),
          new DentalClaim.Procedure("D1110", "Prophylaxis (cleaning) - adult",
            null, null, new java.math.BigDecimal("120.00"), now.minusDays(1)),
          new DentalClaim.Procedure("D2391", "Resin-based composite - one surface, posterior",
            "14", "O", new java.math.BigDecimal("185.00"), now.minusDays(1))
        ),
        new DentalClaim.Diagnosis("K02.9", "Dental caries, unspecified")
      ),
      // Financial
      new DentalClaim.Financial(
        new java.math.BigDecimal("485.00"),
        new DentalClaim.PatientPayment(
          new java.math.BigDecimal("145.50"),
          "transfer",
          now.minusDays(1),
          "TXN-" + timestamp.toInstant().toEpochMilli(),
          "PL61109010140000071219812874"
        ),
        new java.math.BigDecimal("339.50"),
        new java.math.BigDecimal("339.50"),
        new DentalClaim.FinancialBreakdown(
          new java.math.BigDecimal("485.00"),
          new java.math.BigDecimal("0.00"),
          new java.math.BigDecimal("0.00")
        )
      ),
      // Clinical Information
      new DentalClaim.ClinicalInformation(
        "Patient presents for new patient comprehensive examination. Reports sensitivity in upper right quadrant when chewing.",
        "Moderate occlusal decay noted on tooth #14. Cold sensitivity test positive.",
        "Dental caries, tooth #14 - Moderate occlusal decay extending into dentin",
        "Complete caries excavation performed. Conservative class I preparation. Resin composite restoration completed.",
        "Radiolucent area noted on occlusal surface of tooth #14 extending approximately 3-4mm into dentin.",
        "Some sensitivity to hot/cold expected for 1-2 weeks. Avoid chewing hard foods on right side for 24 hours."
      ),
      // Additional Information
      new DentalClaim.AdditionalInformation(
        false, false, false, false, null
      ),
      // Signatures
      new DentalClaim.Signatures(
        now,
        now.minusDays(1),
        "I authorize the release of any medical/dental information necessary to process this claim."
      ),
      // Supporting Documents
      new DentalClaim.SupportingDocuments(
        "RCP-" + now.getYear() + "-SAMPLE",
        true, true, true,
        java.util.List.of("xray_documentation")
      ),
      // Data Quality
      new DentalClaim.DataQuality(
        95,
        java.util.List.of(),
        "High confidence on all extracted fields",
        java.util.List.of()
      )
    );
  }

  /**
   * Request record for submitting a claim
   */
  public record SubmitClaimResponse(
    String claimId,
    String status,
    String message
  ) {
  }

  /**
   * Request record for HITL feedback
   */
  public record HITLFeedbackRequest(String feedback) {
  }

  /**
   * Response record for HITL feedback submission
   */
  public record HITLFeedbackResponse(
    String status,
    String message
  ) {
  }
}
