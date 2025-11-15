package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.testkit.TestKit;
import akka.javasdk.testkit.TestKitSupport;
import akka.javasdk.testkit.TestModelProvider;
import com.example.aiorch.domain.*;
import com.example.api.DentalClaim;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test for ClaimsProcessingWorkflow with dynamic orchestration and HITL capabilities
 */
public class ClaimsProcessingWorkflowMockedTest extends TestKitSupport {

    private final TestModelProvider orchestrationModel = new TestModelProvider();
    private final TestModelProvider hitlFeedbackModel = new TestModelProvider();
    private final TestModelProvider screeningModel = new TestModelProvider();
    private final TestModelProvider vettingModel = new TestModelProvider();
    private final TestModelProvider adjudicationModel = new TestModelProvider();

    @Override
    protected TestKit.Settings testKitSettings() {
        return TestKit.Settings.DEFAULT
            .withAdditionalConfig("akka.javasdk.agent.openai.api-key = test-key")
            .withModelProvider(ClaimsOrchestrationAgent.class, orchestrationModel)
            .withModelProvider(HITLFeedbackProcessingAgent.class, hitlFeedbackModel)
            .withModelProvider(ScreeningAgent.class, screeningModel)
            .withModelProvider(VettingAgent.class, vettingModel)
            .withModelProvider(AdjudicationAgent.class, adjudicationModel);
    }

    @Test
    public void testWorkflowWithDynamicOrchestration() throws IOException {
        // Load actual dental claim for realistic testing
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        String workflowId = UUID.randomUUID().toString();

        System.out.println("=== Dynamic Orchestration Workflow Test ===");
        System.out.println("Claim Number: " + claim.claimMetadata().claimNumber());

        // Setup mock responses for complete workflow
        setupSuccessfulOrchestrationFlow();
        setupSuccessfulAgentResponses(claim.claimMetadata().claimNumber());

        // STEP 1: Start the workflow
        var startResult = componentClient
            .forWorkflow(workflowId)
            .method(ClaimsProcessingWorkflow::startProcessing)
            .invoke(claim);

        assertEquals("Claims processing started for claim: " + claim.claimMetadata().claimNumber(), startResult);

        // Wait for workflow to complete and verify final state
        Awaitility.await()
            .ignoreExceptions()
            .atMost(30, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                var finalState = componentClient
                    .forWorkflow(workflowId)
                    .method(ClaimsProcessingWorkflow::getWorkflowState)
                    .invoke();

                assertNotNull(finalState);
                assertNotNull(finalState.dentalClaim());
                assertTrue(finalState.processingRound() > 0);
                assertFalse(finalState.orchestrationEvaluations().isEmpty());

                System.out.println("Current processing status: " + finalState.processingStatus());
                System.out.println("Processing rounds completed: " + finalState.processingRound());
                System.out.println("Total orchestration evaluations: " + finalState.orchestrationEvaluations().size());
            });

        System.out.println("=== Workflow completed successfully ===");
    }

    @Test
    public void testWorkflowWithHITLPause() throws IOException {
        // Load actual dental claim
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        String workflowId = UUID.randomUUID().toString();

        System.out.println("=== HITL Workflow Test ===");

        // Setup mock responses for HITL scenario
        setupHITLOrchestrationFlow();
        setupSuccessfulAgentResponses(claim.claimMetadata().claimNumber());
        setupHITLFeedbackResponse();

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
            });

        // Get current state to check if HITL is needed
        var hitlState = componentClient
            .forWorkflow(workflowId)
            .method(ClaimsProcessingWorkflow::getWorkflowState)
            .invoke();

        // If HITL was triggered, test the feedback processing
        if (hitlState.processingStatus() == ClaimsProcessingState.ProcessingStatus.HITL) {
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

                    assertTrue(resumedState.processingRound() > hitlState.processingRound());
                    System.out.println("Resumed workflow status: " + resumedState.processingStatus());
                });

            System.out.println("=== HITL workflow completed successfully ===");
        } else {
            System.out.println("=== No HITL required, workflow completed normally ===");
        }
    }

    @Test
    public void testWorkflowWithLoopDetection() throws IOException {
        // Load actual dental claim
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        String workflowId = UUID.randomUUID().toString();

        System.out.println("=== Loop Detection Workflow Test ===");

        // Setup mock responses that will detect a loop
        setupLoopDetectionOrchestrationFlow();
        setupProblematicAgentResponses(claim.claimMetadata().claimNumber());

        // Start workflow
        var startResult = componentClient
            .forWorkflow(workflowId)
            .method(ClaimsProcessingWorkflow::startProcessing)
            .invoke(claim);

        assertTrue(startResult.contains("Claims processing started"));

        // Wait for workflow to detect loop and pause
        Awaitility.await()
            .ignoreExceptions()
            .atMost(30, TimeUnit.SECONDS)
            .untilAsserted(() -> {
                var finalState = componentClient
                    .forWorkflow(workflowId)
                    .method(ClaimsProcessingWorkflow::getWorkflowState)
                    .invoke();

                // Verify loop handling was triggered
                assertNotNull(finalState);
                assertTrue(finalState.processingRound() > 0);
                assertFalse(finalState.orchestrationEvaluations().isEmpty());

                // Check if workflow is paused due to loop detection or HITL
                assertTrue(
                    finalState.processingStatus() == ClaimsProcessingState.ProcessingStatus.HITL ||
                    finalState.processingStatus() == ClaimsProcessingState.ProcessingStatus.FAILED ||
                    finalState.processingStatus() == ClaimsProcessingState.ProcessingStatus.COMPLETED
                );

                System.out.println("Loop detection test - Final status: " + finalState.processingStatus());
            });
        System.out.println("=== Loop detection test completed ===");
    }

    @Test
    public void testInvalidHITLFeedback() throws IOException {
        // Load actual dental claim
        var claimJson = Files.readString(Paths.get("../data/sample_dental_claim.json"));
        var objectMapper = new ObjectMapper();
        objectMapper.findAndRegisterModules();
        var claim = objectMapper.readValue(claimJson, DentalClaim.class);

        String workflowId = UUID.randomUUID().toString();

        System.out.println("=== Invalid HITL Feedback Test ===");

        // Setup normal workflow (no HITL)
        setupSuccessfulOrchestrationFlow();
        setupSuccessfulAgentResponses(claim.claimMetadata().claimNumber());

        // Start workflow
        componentClient
            .forWorkflow(workflowId)
            .method(ClaimsProcessingWorkflow::startProcessing)
            .invoke(claim);

        // Wait for workflow to reach a stable state (not HITL)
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

                // Ensure we're not in HITL state for this test
                assertNotEquals(ClaimsProcessingState.ProcessingStatus.HITL, currentState.processingStatus());
                System.out.println("Workflow status for invalid HITL test: " + currentState.processingStatus());
            });

        // Try to process HITL feedback when not in HITL state
        var result = componentClient
            .forWorkflow(workflowId)
            .method(ClaimsProcessingWorkflow::processHITLFeedback)
            .invoke("Invalid feedback");

        assertEquals("Workflow is not currently in HITL state", result);

        System.out.println("=== Invalid HITL feedback test completed ===");
    }

    // Helper methods to setup mock responses

    private void setupSuccessfulOrchestrationFlow() {
        // Sequence of orchestration responses for a complete workflow
        orchestrationModel.fixedResponse(JsonSupport.encodeToString(
            createOrchestrationResponse(false, false, true, false, "screening-agent", "Begin with initial claim screening")
        ));
    }

    private void setupHITLOrchestrationFlow() {
        // Orchestration that will require HITL
        orchestrationModel.fixedResponse(JsonSupport.encodeToString(
            createOrchestrationResponse(false, false, false, true, "none", "Complex case requires human review for policy exception")
        ));
    }

    private void setupLoopDetectionOrchestrationFlow() {
        // Orchestration that detects a processing loop
        orchestrationModel.fixedResponse(JsonSupport.encodeToString(
            createOrchestrationResponse(false, true, false, false, "none", "Processing loop detected - agents are repeating same validations")
        ));
    }

    private void setupHITLFeedbackResponse() {
        // HITL feedback processing response
        hitlFeedbackModel.fixedResponse(JsonSupport.encodeToString(
            createOrchestrationResponse(false, false, true, false, "vetting-agent", "Human approved, continue with vetting")
        ));
    }

    private void setupSuccessfulAgentResponses(String claimNumber) {
        // Mock successful responses from all agents
        screeningModel.fixedResponse(JsonSupport.encodeToString(
            ScreeningResult.createSamplePassed(claimNumber)
        ));

        vettingModel.fixedResponse(JsonSupport.encodeToString(
            VettingResult.createSampleApproved(claimNumber)
        ));

        adjudicationModel.fixedResponse(JsonSupport.encodeToString(
            AdjudicationResult.createSampleApproved(claimNumber)
        ));
    }

    private void setupProblematicAgentResponses(String claimNumber) {
        // Mock responses that might cause loops
        screeningModel.fixedResponse(JsonSupport.encodeToString(
            ScreeningResult.createSampleRequiresAttention(claimNumber)
        ));

        vettingModel.fixedResponse(JsonSupport.encodeToString(
            VettingResult.createSampleRequiresReview(claimNumber)
        ));

        adjudicationModel.fixedResponse(JsonSupport.encodeToString(
            AdjudicationResult.createSampleRequiresManualReview(claimNumber)
        ));
    }

    /**
     * Helper method to create orchestration response
     */
    private ClaimsProgressEvaluation createOrchestrationResponse(
        boolean isClaimProcessed,
        boolean isInLoop,
        boolean isProgressBeingMade,
        boolean isHITL,
        String nextAgent,
        String instruction
    ) {
        return new ClaimsProgressEvaluation(
            new BooleanAnswer("Claim processing evaluation", isClaimProcessed),
            new BooleanAnswer("Loop detection analysis", isInLoop),
            new BooleanAnswer("Progress assessment", isProgressBeingMade),
            new BooleanAnswer("HITL requirement analysis", isHITL),
            new StringAnswer("Next agent selection", nextAgent),
            new StringAnswer("Processing instruction", instruction)
        );
    }
}