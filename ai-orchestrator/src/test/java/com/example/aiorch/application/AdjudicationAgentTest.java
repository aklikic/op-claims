package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.testkit.TestKit;
import akka.javasdk.testkit.TestKitSupport;
import akka.util.ByteString;
import com.example.aiorch.application.tools.BenefitCalculationService;
import com.example.aiorch.application.tools.CoordinationOfBenefitsService;
import com.example.aiorch.application.tools.PaymentHistoryService;
import com.example.api.DentalClaim;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

public class AdjudicationAgentTest extends TestKitSupport {

    @Override
    protected TestKit.Settings testKitSettings() {
        return TestKit.Settings.DEFAULT;
    }

    @Test
    public void shouldReturnAdjudicationResultUsingComponentClient() throws IOException {
        // Load claim from sample file using JsonSupport with ByteString
        var claimBytes = Files.readAllBytes(Paths.get("../data/sample_dental_claim.json"));
        var claim = JsonSupport.decodeJson(DentalClaim.class, ByteString.fromArray(claimBytes));

        // Call using ComponentClient without mocking
        var result = componentClient
            .forAgent()
            .inSession("adjudication-session")
            .method(AdjudicationAgent::adjudicateClaim)
            .invoke(claim);

        // Simply assert that a result is returned
        assertNotNull(result);
        assertNotNull(result.claimNumber());
        assertNotNull(result.adjudicationStatus());
        assertNotNull(result.recommendedAction());
        assertNotNull(result.paymentCalculation());
        assertNotNull(result.benefitAnalysis());
        assertNotNull(result.deductionsAndAdjustments());

        assertTrue(BenefitCalculationService.called.get());
        assertTrue(PaymentHistoryService.called.get());
        assertTrue(CoordinationOfBenefitsService.called.get());
    }
}