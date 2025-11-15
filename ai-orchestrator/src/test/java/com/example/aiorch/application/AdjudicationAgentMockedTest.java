package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.testkit.TestKit;
import akka.javasdk.testkit.TestKitSupport;
import akka.javasdk.testkit.TestModelProvider;
import com.example.aiorch.domain.AdjudicationResult;
import com.example.api.DentalClaim;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

public class AdjudicationAgentMockedTest extends TestKitSupport {

    private final TestModelProvider adjudicationModel = new TestModelProvider();

    @Override
    protected TestKit.Settings testKitSettings() {
        return TestKit.Settings.DEFAULT
            .withAdditionalConfig("akka.javasdk.agent.openai.api-key = test-key")
            .withModelProvider(AdjudicationAgent.class, adjudicationModel);
    }

    @Test
    public void shouldAdjudicateClaimWithFullPayment() throws IOException {
        // Load sample claim data
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules(); // For LocalDate support
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        // Mock successful adjudication response
        var mockAdjudicationResult = new AdjudicationResult(
            AdjudicationResult.AdjudicationStatus.APPROVED_FOR_PAYMENT,
            "CLM-2024-10-789456",
            "Claim approved for full payment. Deductible already met. Payment amount: $120.00"
        );

        adjudicationModel.fixedResponse(JsonSupport.encodeToString(mockAdjudicationResult));

        // Test the adjudication agent
        var result = componentClient
            .forAgent()
            .inSession("test-session")
            .method(AdjudicationAgent::adjudicateClaim)
            .invoke(claim);

        // Verify the result
        assertNotNull(result);
        assertEquals(AdjudicationResult.AdjudicationStatus.APPROVED_FOR_PAYMENT, result.adjudicationStatus());
        assertEquals("CLM-2024-10-789456", result.claimNumber());
    }

    @Test
    public void shouldAdjudicateClaimWithPartialPayment() throws IOException {
        // Load sample claim data
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        // Mock partial payment adjudication response
        var mockAdjudicationResult = new AdjudicationResult(
            AdjudicationResult.AdjudicationStatus.PARTIAL_PAYMENT,
            "CLM-2024-10-789456",

            "Partial payment approved. Annual maximum limit reached."
        );

        adjudicationModel.fixedResponse(JsonSupport.encodeToString(mockAdjudicationResult));

        // Test the adjudication agent
        var result = componentClient
            .forAgent()
            .inSession("test-session")
            .method(AdjudicationAgent::adjudicateClaim)
            .invoke(claim);

        // Verify the result indicates partial payment
        assertNotNull(result);
        assertEquals(AdjudicationResult.AdjudicationStatus.PARTIAL_PAYMENT, result.adjudicationStatus());
    }

    @Test
    public void shouldDenyClaimPayment() throws IOException {
        // Load sample claim data
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        // Mock denial adjudication response
        var mockAdjudicationResult = new AdjudicationResult(
            AdjudicationResult.AdjudicationStatus.PAYMENT_DENIED,
            "CLM-2024-10-789456",
            "Payment denied. Frequency limit exceeded for preventive cleaning."
        );

        adjudicationModel.fixedResponse(JsonSupport.encodeToString(mockAdjudicationResult));

        // Test the adjudication agent
        var result = componentClient
            .forAgent()
            .inSession("test-session")
            .method(AdjudicationAgent::adjudicateClaim)
            .invoke(claim);

        // Verify the result indicates payment denial
        assertNotNull(result);
        assertEquals(AdjudicationResult.AdjudicationStatus.PAYMENT_DENIED, result.adjudicationStatus());
    }
}