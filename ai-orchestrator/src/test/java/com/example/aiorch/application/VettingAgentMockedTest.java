package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.testkit.TestKit;
import akka.javasdk.testkit.TestKitSupport;
import akka.javasdk.testkit.TestModelProvider;
import com.example.aiorch.domain.VettingResult;
import com.example.api.DentalClaim;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

public class VettingAgentMockedTest extends TestKitSupport {

    private final TestModelProvider vettingModel = new TestModelProvider();

    @Override
    protected TestKit.Settings testKitSettings() {
        return TestKit.Settings.DEFAULT
            .withAdditionalConfig("akka.javasdk.agent.openai.api-key = test-key")
            .withModelProvider(VettingAgent.class, vettingModel);
    }

    @Test
    public void shouldVetClaimWithValidData() throws IOException {
        // Load sample claim data
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules(); // For LocalDate support
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        // Mock successful vetting response
        var mockVettingResult = new VettingResult(
            VettingResult.VettingStatus.APPROVED,
            "CLM-2024-10-789456",
            new VettingResult.BusinessRulesValidation(
                true,
                java.util.List.of(),
                java.util.List.of("Service Date Validation", "Provider NPI Validation")
            ),
            new VettingResult.BenefitScheduleValidation(
                true,
                java.util.List.of(),
                new VettingResult.EstimatedCoverage(
                    java.math.BigDecimal.valueOf(850.00),
                    java.math.BigDecimal.valueOf(680.00),
                    java.math.BigDecimal.valueOf(170.00),
                    80
                )
            ),
            VettingResult.RecommendedAction.AUTO_APPROVE,
            "All validations passed. Claim approved for auto-processing."
        );

        vettingModel.fixedResponse(JsonSupport.encodeToString(mockVettingResult));

        // Test the vetting agent
        var result = componentClient
            .forAgent()
            .inSession("test-session")
            .method(VettingAgent::vetClaim)
            .invoke(claim);

        // Verify the result
        assertNotNull(result);
        assertEquals(VettingResult.VettingStatus.APPROVED, result.overallStatus());
        assertEquals("CLM-2024-10-789456", result.claimNumber());
        assertTrue(result.businessRulesValidation().allRulesPassed());
        assertTrue(result.benefitScheduleValidation().coverageValid());
        assertEquals(VettingResult.RecommendedAction.AUTO_APPROVE, result.recommendedAction());
    }

    @Test
    public void shouldVetClaimWithViolations() throws IOException {
        // Load sample claim data
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        // Mock vetting response with violations
        var mockVettingResult = new VettingResult(
            VettingResult.VettingStatus.REQUIRES_REVIEW,
            "CLM-2024-10-789456",
            new VettingResult.BusinessRulesValidation(
                false,
                java.util.List.of(
                    new VettingResult.RuleViolation(
                        "Service Date Validation",
                        VettingResult.RuleViolation.Severity.ERROR,
                        "Service date is more than 365 days old",
                        "service_details.date_of_service",
                        "Within 365 days",
                        "400+ days ago"
                    )
                ),
                java.util.List.of("Service Date Validation", "Provider NPI Validation")
            ),
            new VettingResult.BenefitScheduleValidation(
                false,
                java.util.List.of(
                    new VettingResult.CoverageIssue(
                        "D6240",
                        VettingResult.CoverageIssue.IssueType.EXCEEDS_ANNUAL_MAXIMUM,
                        "Total charges exceed annual maximum",
                        "Reduced coverage applies"
                    )
                ),
                new VettingResult.EstimatedCoverage(
                    java.math.BigDecimal.valueOf(1800.00),
                    java.math.BigDecimal.valueOf(1200.00),
                    java.math.BigDecimal.valueOf(600.00),
                    67
                )
            ),
            VettingResult.RecommendedAction.MANUAL_REVIEW,
            "Service date violation and annual maximum exceeded. Manual review required."
        );

        vettingModel.fixedResponse(JsonSupport.encodeToString(mockVettingResult));

        // Test the vetting agent
        var result = componentClient
            .forAgent()
            .inSession("test-session")
            .method(VettingAgent::vetClaim)
            .invoke(claim);

        // Verify the result
        assertNotNull(result);
        assertEquals(VettingResult.VettingStatus.REQUIRES_REVIEW, result.overallStatus());
        assertFalse(result.businessRulesValidation().allRulesPassed());
        assertFalse(result.benefitScheduleValidation().coverageValid());
        assertEquals(1, result.businessRulesValidation().ruleViolations().size());
        assertEquals(1, result.benefitScheduleValidation().coverageIssues().size());
        assertEquals(VettingResult.RecommendedAction.MANUAL_REVIEW, result.recommendedAction());
    }

    @Test
    public void shouldRejectClaimWithCriticalViolations() throws IOException {
        // Load sample claim data
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        // Mock vetting response with critical violations
        var mockVettingResult = new VettingResult(
            VettingResult.VettingStatus.REJECTED,
            "CLM-2024-10-789456",
            new VettingResult.BusinessRulesValidation(
                false,
                java.util.List.of(
                    new VettingResult.RuleViolation(
                        "Provider NPI Validation",
                        VettingResult.RuleViolation.Severity.CRITICAL,
                        "Invalid NPI format - not 10 digits",
                        "provider.npi",
                        "10 digit numeric NPI",
                        "123ABC789"
                    )
                ),
                java.util.List.of("Service Date Validation", "Provider NPI Validation")
            ),
            new VettingResult.BenefitScheduleValidation(
                false,
                java.util.List.of(
                    new VettingResult.CoverageIssue(
                        "D9999",
                        VettingResult.CoverageIssue.IssueType.NOT_COVERED,
                        "Procedure not covered by plan",
                        "Claim cannot be processed"
                    )
                ),
                new VettingResult.EstimatedCoverage(
                    java.math.BigDecimal.valueOf(850.00),
                    java.math.BigDecimal.ZERO,
                    java.math.BigDecimal.valueOf(850.00),
                    0
                )
            ),
            VettingResult.RecommendedAction.DENY_CLAIM,
            "Critical NPI validation failure and uncovered procedure. Claim denied."
        );

        vettingModel.fixedResponse(JsonSupport.encodeToString(mockVettingResult));

        // Test the vetting agent
        var result = componentClient
            .forAgent()
            .inSession("test-session")
            .method(VettingAgent::vetClaim)
            .invoke(claim);

        // Verify the result
        assertNotNull(result);
        assertEquals(VettingResult.VettingStatus.REJECTED, result.overallStatus());
        assertEquals(VettingResult.RecommendedAction.DENY_CLAIM, result.recommendedAction());

        // Check for critical violation
        var criticalViolation = result.businessRulesValidation().ruleViolations().get(0);
        assertEquals(VettingResult.RuleViolation.Severity.CRITICAL, criticalViolation.severity());
        assertEquals("Provider NPI Validation", criticalViolation.ruleName());
    }
}