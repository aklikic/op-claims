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
    }
}