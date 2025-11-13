package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.testkit.TestKit;
import akka.javasdk.testkit.TestKitSupport;
import akka.javasdk.testkit.TestModelProvider;
import com.example.aiorch.domain.ScreeningResult;
import com.example.api.DentalClaim;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

public class ScreeningAgentMockedTest extends TestKitSupport {

    private final TestModelProvider screeningModel = new TestModelProvider();

    @Override
    protected TestKit.Settings testKitSettings() {
        return TestKit.Settings.DEFAULT
            .withAdditionalConfig("akka.javasdk.agent.openai.api-key = test-key")
            .withModelProvider(ScreeningAgent.class, screeningModel);
    }

    @Test
    public void shouldScreenClaimWithValidData() throws IOException {
        // Load sample claim data
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules(); // For LocalDate support
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        // Mock successful screening response
        var mockScreeningResult = new ScreeningResult(
            ScreeningResult.ScreeningStatus.PASSED,
            "CLM-2024-10-789456",
            new ScreeningResult.ClaimTypeValidation(
                true,
                "DENTAL_OUTPATIENT",
                java.util.List.of("DENTAL_OUTPATIENT", "DENTAL_ORTHODONTIC", "DENTAL_EMERGENCY"),
                java.util.List.of()
            ),
            new ScreeningResult.CompletenessValidation(
                true,
                95,
                java.util.List.of(),
                java.util.List.of()
            ),
            ScreeningResult.RecommendedAction.PROCEED_TO_VETTING,
            "Claim type valid and all required fields complete. Ready for vetting process."
        );

        screeningModel.fixedResponse(JsonSupport.encodeToString(mockScreeningResult));

        // Test the screening agent
        var result = componentClient
            .forAgent()
            .inSession("test-session")
            .method(ScreeningAgent::screenClaim)
            .invoke(claim);

        // Verify the result
        assertNotNull(result);
        assertEquals(ScreeningResult.ScreeningStatus.PASSED, result.screeningStatus());
        assertEquals("CLM-2024-10-789456", result.claimNumber());
        assertTrue(result.claimTypeValidation().isValidClaimType());
        assertTrue(result.completenessValidation().isComplete());
        assertEquals(ScreeningResult.RecommendedAction.PROCEED_TO_VETTING, result.recommendedAction());
    }

    @Test
    public void shouldScreenClaimWithMissingFields() throws IOException {
        // Load sample claim data
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        // Mock screening response with missing fields
        var mockScreeningResult = new ScreeningResult(
            ScreeningResult.ScreeningStatus.REQUIRES_ATTENTION,
            "CLM-2024-10-789456",
            new ScreeningResult.ClaimTypeValidation(
                true,
                "DENTAL_OUTPATIENT",
                java.util.List.of("DENTAL_OUTPATIENT", "DENTAL_ORTHODONTIC", "DENTAL_EMERGENCY"),
                java.util.List.of()
            ),
            new ScreeningResult.CompletenessValidation(
                false,
                75,
                java.util.List.of(
                    new ScreeningResult.MissingField(
                        "provider.license_number",
                        "provider",
                        ScreeningResult.MissingField.FieldSeverity.REQUIRED,
                        "Provider license number is required for claim processing"
                    )
                ),
                java.util.List.of("provider")
            ),
            ScreeningResult.RecommendedAction.REQUEST_ADDITIONAL_INFO,
            "Claim type valid but missing required provider information. Additional details needed."
        );

        screeningModel.fixedResponse(JsonSupport.encodeToString(mockScreeningResult));

        // Test the screening agent
        var result = componentClient
            .forAgent()
            .inSession("test-session")
            .method(ScreeningAgent::screenClaim)
            .invoke(claim);

        // Verify the result indicates attention required
        assertNotNull(result);
        assertEquals(ScreeningResult.ScreeningStatus.REQUIRES_ATTENTION, result.screeningStatus());
        assertFalse(result.completenessValidation().isComplete());
        assertEquals(ScreeningResult.RecommendedAction.REQUEST_ADDITIONAL_INFO, result.recommendedAction());
        assertEquals(1, result.completenessValidation().missingRequiredFields().size());

        // Verify specific missing field details
        var missingField = result.completenessValidation().missingRequiredFields().get(0);
        assertEquals("provider.license_number", missingField.fieldName());
        assertEquals(ScreeningResult.MissingField.FieldSeverity.REQUIRED, missingField.severity());
    }

    @Test
    public void shouldRejectClaimWithUnsupportedType() throws IOException {
        // Load sample claim data
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        // Mock screening response with unsupported claim type
        var mockScreeningResult = new ScreeningResult(
            ScreeningResult.ScreeningStatus.FAILED,
            "CLM-2024-10-789456",
            new ScreeningResult.ClaimTypeValidation(
                false,
                "MEDICAL_INPATIENT",
                java.util.List.of("DENTAL_OUTPATIENT", "DENTAL_ORTHODONTIC", "DENTAL_EMERGENCY"),
                java.util.List.of(
                    new ScreeningResult.TypeIssue(
                        ScreeningResult.TypeIssue.TypeIssueType.UNSUPPORTED_CLAIM_TYPE,
                        "Medical inpatient claims not supported by dental processing system",
                        "claim_metadata.claim_type"
                    )
                )
            ),
            new ScreeningResult.CompletenessValidation(
                false,
                30,
                java.util.List.of(),
                java.util.List.of("service_details", "provider")
            ),
            ScreeningResult.RecommendedAction.RETURN_TO_SUBMITTER,
            "Unsupported claim type. Claim cannot be processed by dental system."
        );

        screeningModel.fixedResponse(JsonSupport.encodeToString(mockScreeningResult));

        // Test the screening agent
        var result = componentClient
            .forAgent()
            .inSession("test-session")
            .method(ScreeningAgent::screenClaim)
            .invoke(claim);

        // Verify the result indicates rejection
        assertNotNull(result);
        assertEquals(ScreeningResult.ScreeningStatus.FAILED, result.screeningStatus());
        assertEquals(ScreeningResult.RecommendedAction.RETURN_TO_SUBMITTER, result.recommendedAction());
        assertFalse(result.claimTypeValidation().isValidClaimType());

        // Verify type issue details
        assertEquals(1, result.claimTypeValidation().typeIssues().size());
        var typeIssue = result.claimTypeValidation().typeIssues().get(0);
        assertEquals(ScreeningResult.TypeIssue.TypeIssueType.UNSUPPORTED_CLAIM_TYPE, typeIssue.issueType());
        assertEquals("claim_metadata.claim_type", typeIssue.fieldAffected());
    }
}