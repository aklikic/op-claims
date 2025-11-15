package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.testkit.TestKitSupport;
import akka.util.ByteString;
import com.example.aiorch.application.ClaimsOrchestrationAgent.ProgressRequest;
import com.example.aiorch.application.HITLFeedbackProcessingAgent.HITLFeedbackRequest;
import com.example.aiorch.domain.*;
import com.example.api.DentalClaim;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test for ClaimsOrchestrationAgent using AgentRegistry to populate request
 */
public class ClaimsProcessingWorkflowTest extends TestKitSupport {

    @Test
    public void testFullWorkflowIntegrationWithRegistry() throws IOException {

        // Load actual dental claim for realistic testing
        byte[] claimBytes = Files.readAllBytes(Path.of("../data/sample_dental_claim.json"));
        ByteString claimByteString = ByteString.fromArray(claimBytes);
        DentalClaim claim = JsonSupport.decodeJson(DentalClaim.class, claimByteString);
        String workflowId = UUID.randomUUID().toString();

        System.out.println("=== Workflow Test ===");
        String sessionId = UUID.randomUUID().toString();

        // Start workflow
        var startResult = componentClient
                .forWorkflow(workflowId)
                .method(ClaimsProcessingWorkflow::startProcessing)
                .invoke(claim);

        assertTrue(startResult.contains("Claims processing started"));

        // Wait for workflow to reach HITL state or complete normally
        Awaitility.await()
                .ignoreExceptions()
                .atMost(30, TimeUnit.SECONDS)
                .untilAsserted(() -> {
                    var currentState = componentClient
                            .forWorkflow(workflowId)
                            .method(ClaimsProcessingWorkflow::getWorkflowState)
                            .invoke();

                    assertNotNull(currentState);
                    assertTrue(currentState.processingRound() > 0);
                    System.out.println("Current workflow status: " + currentState.processingStatus());

                    // Check if workflow reached HITL state or completed
                    assertTrue(
                            currentState.processingStatus() == ClaimsProcessingState.ProcessingStatus.HITL ||
                                    currentState.processingStatus() == ClaimsProcessingState.ProcessingStatus.COMPLETED ||
                                    currentState.processingStatus() == ClaimsProcessingState.ProcessingStatus.FAILED
                    );

                    // If HITL was triggered, test the feedback processing
                    if (currentState.processingStatus() == ClaimsProcessingState.ProcessingStatus.HITL) {
                        System.out.println("HITL detected, testing feedback processing...");

                        // Process HITL feedback to resume workflow
                        var resumeResult = componentClient
                                .forWorkflow(workflowId)
                                .method(ClaimsProcessingWorkflow::processHITLFeedback)
                                .invoke("Human reviewer approved the policy exception. Proceed with normal vetting.");

                        assertEquals("HITL feedback processed, resuming workflow", resumeResult);

                        // Wait for workflow to resume after HITL feedback
                        Awaitility.await()
                                .ignoreExceptions()
                                .atMost(30, TimeUnit.SECONDS)
                                .untilAsserted(() -> {
                                    var resumedState = componentClient
                                            .forWorkflow(workflowId)
                                            .method(ClaimsProcessingWorkflow::getWorkflowState)
                                            .invoke();

                                    assertTrue(resumedState.processingRound() > currentState.processingRound());
                                    System.out.println("Resumed workflow status: " + resumedState.processingStatus());
                                });

                        System.out.println("=== HITL workflow completed successfully ===");
                    } else {
                        System.out.println("=== No HITL required, workflow completed normally ===");
                    }
                });




    }


}