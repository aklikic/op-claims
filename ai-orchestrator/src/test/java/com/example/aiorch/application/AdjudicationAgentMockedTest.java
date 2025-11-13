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
            new AdjudicationResult.PaymentCalculation(
                BigDecimal.valueOf(150.00),
                BigDecimal.valueOf(120.00),
                BigDecimal.ZERO,
                BigDecimal.valueOf(30.00),
                BigDecimal.valueOf(120.00),
                java.util.List.of(
                    new AdjudicationResult.ProcedureCalculation(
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
            new AdjudicationResult.BenefitAnalysis(
                BigDecimal.valueOf(1500.00),
                BigDecimal.valueOf(380.00),
                BigDecimal.valueOf(1120.00),
                BigDecimal.valueOf(50.00),
                BigDecimal.valueOf(50.00),
                BigDecimal.ZERO,
                java.util.List.of()
            ),
            new AdjudicationResult.DeductionsAndAdjustments(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new AdjudicationResult.CoordinationOfBenefits(false, "", "", BigDecimal.ZERO, BigDecimal.ZERO),
                java.util.List.of()
            ),
            AdjudicationResult.RecommendedAction.PROCESS_PAYMENT,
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
        assertEquals(BigDecimal.valueOf(120.00), result.paymentCalculation().totalApproved());
        assertEquals(AdjudicationResult.RecommendedAction.PROCESS_PAYMENT, result.recommendedAction());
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
            new AdjudicationResult.PaymentCalculation(
                BigDecimal.valueOf(2000.00),
                BigDecimal.valueOf(1200.00),
                BigDecimal.valueOf(800.00),
                BigDecimal.valueOf(300.00),
                BigDecimal.valueOf(1200.00),
                java.util.List.of()
            ),
            new AdjudicationResult.BenefitAnalysis(
                BigDecimal.valueOf(1500.00),
                BigDecimal.valueOf(300.00),
                BigDecimal.valueOf(1200.00),
                BigDecimal.valueOf(100.00),
                BigDecimal.valueOf(100.00),
                BigDecimal.ZERO,
                java.util.List.of(
                    new AdjudicationResult.BenefitLimitation(
                        "D6240",
                        AdjudicationResult.BenefitLimitation.LimitationType.ANNUAL_LIMIT,
                        "$1,500 annual maximum",
                        null,
                        null,
                        "Payment limited by annual maximum"
                    )
                )
            ),
            new AdjudicationResult.DeductionsAndAdjustments(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new AdjudicationResult.CoordinationOfBenefits(false, "", "", BigDecimal.ZERO, BigDecimal.ZERO),
                java.util.List.of()
            ),
            AdjudicationResult.RecommendedAction.PARTIAL_PAYMENT_APPROVAL,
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
        assertEquals(BigDecimal.valueOf(1200.00), result.paymentCalculation().totalApproved());
        assertEquals(BigDecimal.valueOf(800.00), result.paymentCalculation().totalDenied());
        assertEquals(AdjudicationResult.RecommendedAction.PARTIAL_PAYMENT_APPROVAL, result.recommendedAction());

        // Verify benefit limitation
        assertEquals(1, result.benefitAnalysis().benefitLimitations().size());
        var limitation = result.benefitAnalysis().benefitLimitations().get(0);
        assertEquals(AdjudicationResult.BenefitLimitation.LimitationType.ANNUAL_LIMIT, limitation.limitationType());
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
            new AdjudicationResult.PaymentCalculation(
                BigDecimal.valueOf(300.00),
                BigDecimal.ZERO,
                BigDecimal.valueOf(300.00),
                BigDecimal.valueOf(300.00),
                BigDecimal.ZERO,
                java.util.List.of()
            ),
            new AdjudicationResult.BenefitAnalysis(
                BigDecimal.valueOf(1500.00),
                BigDecimal.valueOf(200.00),
                BigDecimal.valueOf(1300.00),
                BigDecimal.valueOf(50.00),
                BigDecimal.valueOf(25.00),
                BigDecimal.valueOf(25.00),
                java.util.List.of(
                    new AdjudicationResult.BenefitLimitation(
                        "D1110",
                        AdjudicationResult.BenefitLimitation.LimitationType.FREQUENCY_LIMIT,
                        "2 cleanings per year",
                        "2024-09-15",
                        90,
                        "Service denied due to frequency limitation"
                    )
                )
            ),
            new AdjudicationResult.DeductionsAndAdjustments(
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                new AdjudicationResult.CoordinationOfBenefits(false, "", "", BigDecimal.ZERO, BigDecimal.ZERO),
                java.util.List.of()
            ),
            AdjudicationResult.RecommendedAction.DENY_PAYMENT,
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
        assertEquals(BigDecimal.ZERO, result.paymentCalculation().totalApproved());
        assertEquals(BigDecimal.valueOf(300.00), result.paymentCalculation().totalDenied());
        assertEquals(AdjudicationResult.RecommendedAction.DENY_PAYMENT, result.recommendedAction());

        // Verify frequency limitation
        var limitation = result.benefitAnalysis().benefitLimitations().get(0);
        assertEquals(AdjudicationResult.BenefitLimitation.LimitationType.FREQUENCY_LIMIT, limitation.limitationType());
        assertEquals(90, limitation.daysUntilNextEligible());
    }
}