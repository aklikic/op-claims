package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.testkit.TestKit;
import akka.javasdk.testkit.TestKitSupport;
import akka.util.ByteString;
import com.example.api.DentalClaim;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

public class VettingAgentComponentClientTest extends TestKitSupport {

    @Override
    protected TestKit.Settings testKitSettings() {
        return TestKit.Settings.DEFAULT;
    }

    @Test
    public void shouldReturnResultUsingComponentClient() throws IOException {
        // Load claim from sample file using JsonSupport with ByteString
        var claimBytes = Files.readAllBytes(Paths.get("../data/sample_dental_claim.json"));
        var claim = JsonSupport.decodeJson(DentalClaim.class, ByteString.fromArray(claimBytes));

        // Call using ComponentClient without mocking
        var result = componentClient
            .forAgent()
            .inSession("test-session")
            .method(VettingAgent::vetClaim)
            .invoke(claim);

        assertNotNull(result);
        assertNotNull(result.claimNumber());
        assertNotNull(result.overallStatus());
        assertNotNull(result.recommendedAction());
    }
}