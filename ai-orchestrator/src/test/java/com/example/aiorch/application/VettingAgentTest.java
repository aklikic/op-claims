package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.testkit.TestKitSupport;
import akka.util.ByteString;
import com.example.aiorch.application.tools.ClaimsHistoryService;
import com.example.aiorch.application.tools.PolicyDetailsService;
import com.example.aiorch.application.tools.ProviderVerificationService;
import com.example.api.DentalClaim;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test for VettingAgent with external tools integration through dependency injection
 */
public class VettingAgentTest extends TestKitSupport {

    @Test
    public void testVettingAgentWithExternalTools() throws IOException {
        // Load sample claim
        byte[] claimBytes = Files.readAllBytes(Path.of("../data/sample_dental_claim.json"));
        ByteString claimByteString = ByteString.fromArray(claimBytes);
        DentalClaim claim = JsonSupport.decodeJson(DentalClaim.class, claimByteString);

        String sessionId = UUID.randomUUID().toString();

        // Call VettingAgent with external tools
        var result = componentClient
                .forAgent()
                .inSession(sessionId)
                .method(VettingAgent::vetClaim)
                .invoke(claim);

        // Verify result is returned and has basic structure
        assertNotNull(result);
        assertNotNull(result.claimNumber());
        assertNotNull(result.overallStatus());

        assertTrue(ClaimsHistoryService.called.get());
        assertTrue(PolicyDetailsService.called.get());
        assertTrue(ProviderVerificationService.called.get());

        System.out.println("Vetting result: " + result);
    }

    @Test
    public void testVettingAgentWithExternalToolsHitl() throws IOException {
        // Load sample claim
        byte[] claimBytes = Files.readAllBytes(Path.of("../data/sample_dental_claim_hitl.json"));
        ByteString claimByteString = ByteString.fromArray(claimBytes);
        DentalClaim claim = JsonSupport.decodeJson(DentalClaim.class, claimByteString);

        String sessionId = UUID.randomUUID().toString();

        // Call VettingAgent with external tools
        var result = componentClient
                .forAgent()
                .inSession(sessionId)
                .method(VettingAgent::vetClaim)
                .invoke(claim);

        // Verify result is returned and has basic structure
        assertNotNull(result);
        assertNotNull(result.claimNumber());
        assertNotNull(result.overallStatus());

        assertTrue(ClaimsHistoryService.called.get());
        assertTrue(PolicyDetailsService.called.get());
        assertTrue(ProviderVerificationService.called.get());

        System.out.println("Vetting result: " + result);
    }
}