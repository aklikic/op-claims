package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.testkit.TestKitSupport;
import akka.util.ByteString;
import com.example.aiorch.application.ClaimsOrchestrationAgent.ProgressRequest;
import com.example.aiorch.application.HITLFeedbackProcessingAgent.HITLFeedbackRequest;
import com.example.aiorch.domain.ClaimsProgressEvaluation;
import com.example.aiorch.domain.ScreeningResult;
import com.example.aiorch.domain.VettingResult;
import com.example.aiorch.domain.AdjudicationResult;
import com.example.api.DentalClaim;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive test for ClaimsOrchestrationAgent using AgentRegistry to populate request
 */
public class ClaimsOrchestrationAgentTest extends TestKitSupport {

    @Test
    public void testProgressEvaluationWithAgentRegistry() {
        String sessionId = UUID.randomUUID().toString();

        // Use AgentRegistry to get available agents
        var agentRegistry = testKit.getAgentRegistry();
        var workerAgents = agentRegistry.agentsWithRole("worker");
        

        // Build participant names from registry
        List<String> participantNames = workerAgents.stream()
            .map(agent -> agent.id())
            .toList();

        // Build team description from registry
        String teamDescription = workerAgents.stream()
            .map(agent -> agent.id() + ": " + agent.description())
            .reduce((a, b) -> a + "\n" + b)
            .orElse("No agents available");

        // Create request using AgentRegistry data
        ProgressRequest request = new ProgressRequest(
            "CLM-2024-001",
            "Initial claim screening and validation using dynamically discovered agents",
            teamDescription,
            participantNames,
            1
        );

        var result = componentClient
                .forAgent()
                .inSession(sessionId)
                .method(ClaimsOrchestrationAgent::evaluateProcessingProgress)
                .invoke(request);

        // Verify result structure
        assertNotNull(result);
        assertNotNull(result.isClaimProcessed());
        assertNotNull(result.isInLoop());
        assertNotNull(result.isProgressBeingMade());
        assertNotNull(result.isHITL());
        assertNotNull(result.nextAgent());
        assertNotNull(result.instruction());

        // Verify that the selected next agent is one of our discovered agents
        assertNotNull(result.nextAgent().answer());
        assertTrue(participantNames.contains(result.nextAgent().answer()),
            "Selected agent should be one of the discovered agents: " + participantNames);

        System.out.println("Discovered agents: " + participantNames);
        System.out.println("Team description:\n" + teamDescription);
        System.out.println("Orchestration result: " + result);
    }

    @Test
    public void testProgressEvaluationMidProcessingWithRegistry() {
        String sessionId = UUID.randomUUID().toString();

        // Use AgentRegistry to populate request
        var agentRegistry = testKit.getAgentRegistry();
        var workerAgents = agentRegistry.agentsWithRole("worker");


        // Build participant names from registry
        List<String> participantNames = workerAgents.stream()
                .map(agent -> agent.id())
                .toList();

        // Build team description from registry
        String teamDescription = workerAgents.stream()
                .map(agent -> agent.id() + ": " + agent.description())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("No agents available");

        // Simulate mid-processing scenario
        ProgressRequest request = new ProgressRequest(
            "CLM-2024-002",
            "Claim has passed initial screening, now proceeding with detailed vetting and business rules validation",
            teamDescription,
            participantNames,
            2
        );

        var result = componentClient
                .forAgent()
                .inSession(sessionId)
                .method(ClaimsOrchestrationAgent::evaluateProcessingProgress)
                .invoke(request);

        assertNotNull(result);
        assertFalse(result.isClaimProcessed().answer(), "Claim should not be fully processed in mid-phase");
        assertTrue(result.isProgressBeingMade().answer(), "Should be making forward progress in mid-phase");
        assertTrue(participantNames.contains(result.nextAgent().answer()),
            "Selected agent should be one of the available agents");

        System.out.println("Mid-processing evaluation with registry: " + result);
    }

    @Test
    public void testProgressEvaluationPotentialLoopWithRegistry() {
        String sessionId = UUID.randomUUID().toString();

        // Use AgentRegistry to populate request
        var agentRegistry = testKit.getAgentRegistry();
        var workerAgents = agentRegistry.agentsWithRole("worker");


        // Build participant names from registry
        List<String> participantNames = workerAgents.stream()
                .map(agent -> agent.id())
                .toList();

        // Build team description from registry
        String teamDescription = workerAgents.stream()
                .map(agent -> agent.id() + ": " + agent.description())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("No agents available");

        // Simulate potential loop scenario
        ProgressRequest request = new ProgressRequest(
            "CLM-2024-004",
            "Claim has been rejected by vetting agent due to incomplete information. Provider has resubmitted the same information. This is the 4th round of the same validation failure",
            teamDescription,
            participantNames,
            5  // High processing round indicates potential loop
        );

        var result = componentClient
                .forAgent()
                .inSession(sessionId)
                .method(ClaimsOrchestrationAgent::evaluateProcessingProgress)
                .invoke(request);

        assertNotNull(result);
        System.out.println("Loop detection evaluation: " + result);
        System.out.println("Loop detected: " + result.isInLoop().answer());
        System.out.println("Progress being made: " + result.isProgressBeingMade().answer());

        // The AI should provide reasonable guidance for loop scenarios
        assertNotNull(result.instruction().answer());
        assertTrue(result.instruction().answer().length() > 10, "Should provide meaningful instruction");
    }

    @Test
    public void testProgressEvaluationHITLScenarioWithRegistry() {
        String sessionId = UUID.randomUUID().toString();

        // Use AgentRegistry to populate request
        var agentRegistry = testKit.getAgentRegistry();
        var workerAgents = agentRegistry.agentsWithRole("worker");


        // Build participant names from registry
        List<String> participantNames = workerAgents.stream()
                .map(agent -> agent.id())
                .toList();

        // Build team description from registry
        String teamDescription = workerAgents.stream()
                .map(agent -> agent.id() + ": " + agent.description())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("No agents available");

        // Simulate HITL scenario
        ProgressRequest request = new ProgressRequest(
            "CLM-2024-005",
            "Complex orthodontic claim with multiple unusual procedure combinations. Vetting agent found policy edge cases that need manual review. Total claim amount exceeds normal thresholds",
            teamDescription,
            participantNames,
            2
        );

        var result = componentClient
                .forAgent()
                .inSession(sessionId)
                .method(ClaimsOrchestrationAgent::evaluateProcessingProgress)
                .invoke(request);

        assertNotNull(result);
        System.out.println("HITL scenario evaluation: " + result);
        System.out.println("HITL required: " + result.isHITL().answer());
        System.out.println("HITL reasoning: " + result.isHITL().reason());
        System.out.println("Recommended next agent: " + result.nextAgent().answer());
        System.out.println("Special instructions: " + result.instruction().answer());

        // For complex cases, should provide detailed guidance
        assertNotNull(result.instruction().answer());
        assertTrue(result.instruction().answer().length() > 20, "Should provide detailed instruction for complex cases");

        // Type-safe HITL checking
        assertNotNull(result.isHITL());

        if (result.isHITL().answer()) {
            System.out.println("✓ Orchestrator correctly identified HITL requirement: " + result.isHITL().reason());
            assertNotNull(result.isHITL().reason(), "HITL reasoning should be provided");
            assertFalse(result.isHITL().reason().isEmpty(), "HITL reasoning should not be empty");
        } else {
            System.out.println("○ Orchestrator determined automated processing can continue");
        }
    }

//    @Test
//    public void testFullWorkflowIntegrationWithRegistry() throws IOException {
//        // Load actual dental claim for realistic testing
//        byte[] claimBytes = Files.readAllBytes(Path.of("../data/sample_dental_claim.json"));
//        ByteString claimByteString = ByteString.fromArray(claimBytes);
//        DentalClaim claim = JsonSupport.decodeJson(DentalClaim.class, claimByteString);
//
//        String sessionId = UUID.randomUUID().toString();
//
//        var agentRegistry = testKit.getAgentRegistry();
//        var workerAgents = agentRegistry.agentsWithRole("worker");
//
//        // Build participant names from registry
//        List<String> participantNames = workerAgents.stream()
//                .map(agent -> agent.id())
//                .toList();
//
//        // Build team description from registry
//        String teamDescription = workerAgents.stream()
//                .map(agent -> agent.id() + ": " + agent.description())
//                .reduce((a, b) -> a + "\n" + b)
//                .orElse("No agents available");
//
//        System.out.println("=== Full Workflow Integration Test ===");
//        System.out.println("Discovered agents: " + participantNames);
//
//        // Initialize workflow state variables with proper types
//        String currentTask = "Initial processing of dental claim: " + claim.serviceDetails().procedures().size() +
//                " procedures, total amount: $" + claim.financial().totalCharges();
//        ScreeningResult screeningResult = null;
//        VettingResult vettingResult = null;
//        AdjudicationResult adjudicationResult = null;
//
//        // STEP 1: Initial orchestration - determine which agent should start
//        ProgressRequest initialRequest = new ProgressRequest(
//            claim.claimMetadata().claimNumber(),
//            currentTask,
//            teamDescription,
//            participantNames,
//            1
//        );
//
//        var step1Orchestration = componentClient
//                .forAgent()
//                .inSession(sessionId + "-orchestration")
//                .method(ClaimsOrchestrationAgent::evaluateProcessingProgress)
//                .invoke(initialRequest);
//
//        assertNotNull(step1Orchestration);
//        System.out.println("STEP 1 - Initial Orchestration: Next agent = " + step1Orchestration.nextAgent().answer());
//        System.out.println("HITL required: " + step1Orchestration.isHITL().answer());
//        System.out.println("HITL reasoning: " + step1Orchestration.isHITL().reason());
//        System.out.println("Instruction: " + step1Orchestration.instruction().answer());
//
//        // Check if HITL is required at the start
//        if (step1Orchestration.isHITL().answer()) {
//            System.out.println("⚠️  HITL required from the start: " + step1Orchestration.isHITL().reason());
//
//            // MOCK HUMAN RESPONSE - Simulate what a human reviewer would say
//            String mockHumanResponse = "I reviewed the dental claim for $" + claim.financial().totalCharges() +
//                " with " + claim.serviceDetails().procedures().size() + " procedures. " +
//                "The claim appears valid for routine dental work. I approve processing with standard coverage rates. " +
//                "Please continue with vetting to verify provider credentials and policy compliance.";
//
//            HITLFeedbackRequest hitlRequest = new HITLFeedbackRequest(
//                claim.claimMetadata().claimNumber(),
//                step1Orchestration.isHITL().reason(), // Original HITL issue
//                mockHumanResponse, // Mocked human decision
//                teamDescription,
//                participantNames,
//                1
//            );
//
//            var hitlResult = componentClient
//                    .forAgent()
//                    .inSession(sessionId + "-hitl")
//                    .method(HITLFeedbackProcessingAgent::processHITLFeedback)
//                    .invoke(hitlRequest);
//
//            System.out.println("🧑‍💼 MOCK HUMAN FEEDBACK PROCESSED:");
//            System.out.println("- Human said: " + mockHumanResponse);
//            System.out.println("- AI interpreted - Claim processed: " + hitlResult.isClaimProcessed().answer());
//            System.out.println("- AI interpreted - Progress being made: " + hitlResult.isProgressBeingMade().answer());
//            System.out.println("- AI interpreted - Additional HITL required: " + hitlResult.isHITL().answer());
//            System.out.println("- AI interpreted - Next agent: " + hitlResult.nextAgent().answer());
//            System.out.println("- AI interpreted - Instructions: " + hitlResult.instruction().answer());
//
//            // Continue workflow with human-guided decision
//            currentTask = "Human reviewer approved claim processing. " + hitlResult.instruction().answer();
//
//            // Update next agent based on human feedback processing
//            if (hitlResult.nextAgent().answer().contains("screening")) {
//                // Continue with screening as human directed
//                screeningResult = componentClient
//                        .forAgent()
//                        .inSession(sessionId + "-screening")
//                        .method(ScreeningAgent::screenClaim)
//                        .invoke(claim);
//                currentTask = "Screening completed with status: " + screeningResult.screeningStatus() +
//                             " (after human approval). Ready for next processing step.";
//                System.out.println("STEP 2 - Screening result (post-HITL): " + screeningResult.screeningStatus());
//            } else if (hitlResult.nextAgent().answer().contains("vetting")) {
//                // Skip screening, go directly to vetting as human directed
//                vettingResult = componentClient
//                        .forAgent()
//                        .inSession(sessionId + "-vetting")
//                        .method(VettingAgent::vetClaim)
//                        .invoke(claim);
//                currentTask = "Vetting completed with status: " + vettingResult.overallStatus() +
//                             " (after human approval). Ready for next processing step.";
//                System.out.println("STEP 2 - Vetting result (post-HITL): " + vettingResult.overallStatus());
//            }
//        } else {
//            // STEP 2: Execute first agent (typically screening) - no HITL required
//            System.out.println("No HITL required, continuing with normal workflow");
//        }
//
//        // Continue with normal workflow steps if no HITL was processed
//        if (!step1Orchestration.isHITL().answer()) {
//            currentTask = "Claim passed initial orchestration. Executing " + step1Orchestration.nextAgent().answer();
//
//            if (step1Orchestration.nextAgent().answer().contains("screening")) {
//                screeningResult = componentClient
//                        .forAgent()
//                        .inSession(sessionId + "-screening")
//                        .method(ScreeningAgent::screenClaim)
//                        .invoke(claim);
//                currentTask = "Screening completed with status: " + screeningResult.screeningStatus() +
//                             ". Ready for next processing step.";
//                System.out.println("STEP 2 - Screening result: " + screeningResult.screeningStatus());
//            }
//        }
//
//        // STEP 3: Orchestration after first step
//        ProgressRequest step2Request = new ProgressRequest(
//            claim.claimMetadata().claimNumber(),
//            currentTask,
//            teamDescription,
//            participantNames,
//            2
//        );
//
//        var step2Orchestration = componentClient
//                .forAgent()
//                .inSession(sessionId + "-orchestration")
//                .method(ClaimsOrchestrationAgent::evaluateProcessingProgress)
//                .invoke(step2Request);
//
//        System.out.println("STEP 3 - After first step Orchestration: Next agent = " + step2Orchestration.nextAgent().answer());
//        System.out.println("HITL required: " + step2Orchestration.isHITL().answer());
//        System.out.println("Instruction: " + step2Orchestration.instruction().answer());
//
//        // Check for HITL during mid-processing
//        if (step2Orchestration.isHITL().answer()) {
//            System.out.println("⚠️  HITL required mid-processing: " + step2Orchestration.isHITL().reason());
//
//            // MOCK HUMAN RESPONSE for mid-processing issue
//            String mockMidProcessingResponse = "I reviewed the issue. " + step2Orchestration.isHITL().reason() +
//                " After analysis, I recommend continuing with vetting but using enhanced validation rules. " +
//                "The claim requires additional scrutiny due to its complexity.";
//
//            HITLFeedbackRequest midHitlRequest = new HITLFeedbackRequest(
//                claim.claimMetadata().claimNumber(),
//                step2Orchestration.isHITL().reason(),
//                mockMidProcessingResponse,
//                teamDescription,
//                participantNames,
//                2
//            );
//
//            var midHitlResult = componentClient
//                    .forAgent()
//                    .inSession(sessionId + "-hitl-mid")
//                    .method(HITLFeedbackProcessingAgent::processHITLFeedback)
//                    .invoke(midHitlRequest);
//
//            System.out.println("🧑‍💼 MID-PROCESSING HUMAN FEEDBACK:");
//            System.out.println("- Human said: " + mockMidProcessingResponse);
//            System.out.println("- AI decision: " + midHitlResult.nextAgent().answer());
//            System.out.println("- AI instructions: " + midHitlResult.instruction().answer());
//
//            // Update orchestration result with HITL guidance
//            step2Orchestration = midHitlResult;
//        }
//
//        // STEP 4: Execute second agent (typically vetting)
//        currentTask = "Previous step completed. Executing " + step2Orchestration.nextAgent().answer();
//        Object secondResult = null;
//
//        if (step2Orchestration.nextAgent().answer().contains("vetting")) {
//            vettingResult = componentClient
//                    .forAgent()
//                    .inSession(sessionId + "-vetting")
//                    .method(VettingAgent::vetClaim)
//                    .invoke(claim);
//            secondResult = vettingResult;
//            currentTask = "Vetting completed with status: " + vettingResult.overallStatus() +
//                         ". Ready for final processing step.";
//            System.out.println("STEP 4 - Vetting result: " + vettingResult.overallStatus());
//        }
//
//        // STEP 5: Orchestration after second step
//        ProgressRequest step3Request = new ProgressRequest(
//            claim.claimMetadata().claimNumber(),
//            currentTask,
//            teamDescription,
//            participantNames,
//            3
//        );
//
//        var step3Orchestration = componentClient
//                .forAgent()
//                .inSession(sessionId + "-orchestration")
//                .method(ClaimsOrchestrationAgent::evaluateProcessingProgress)
//                .invoke(step3Request);
//
//        System.out.println("STEP 5 - After second step Orchestration: Next agent = " + step3Orchestration.nextAgent().answer());
//        System.out.println("Instruction: " + step3Orchestration.instruction().answer());
//
//        // STEP 6: Execute final agent (typically adjudication)
//        currentTask = "Previous steps completed successfully. Executing " + step3Orchestration.nextAgent().answer();
//        Object finalResult = null;
//
//        if (step3Orchestration.nextAgent().answer().contains("adjudication")) {
//            adjudicationResult = componentClient
//                    .forAgent()
//                    .inSession(sessionId + "-adjudication")
//                    .method(AdjudicationAgent::adjudicateClaim)
//                    .invoke(claim);
//            finalResult = adjudicationResult;
//            currentTask = "Adjudication completed with decision: " + adjudicationResult.adjudicationStatus() +
//                         ". All processing steps completed.";
//            System.out.println("STEP 6 - Adjudication result: " + adjudicationResult.adjudicationStatus());
//        }
//
//        // STEP 7: Final orchestration to confirm completion
//        ProgressRequest finalRequest = new ProgressRequest(
//            claim.claimMetadata().claimNumber(),
//            currentTask,
//            teamDescription,
//            participantNames,
//            4
//        );
//
//        var finalOrchestration = componentClient
//                .forAgent()
//                .inSession(sessionId + "-orchestration")
//                .method(ClaimsOrchestrationAgent::evaluateProcessingProgress)
//                .invoke(finalRequest);
//
//        System.out.println("STEP 7 - Final Orchestration: Claim processed = " + finalOrchestration.isClaimProcessed().answer());
//        System.out.println("Final status: " + finalOrchestration.isClaimProcessed().reason());
//
//        // Verify the complete workflow
//        assertNotNull(firstResult, "First processing step should have completed");
//        assertNotNull(secondResult, "Second processing step should have completed");
//        assertNotNull(finalResult, "Final processing step should have completed");
//
//        // Verify orchestration guided each step
//        assertNotNull(step1Orchestration.nextAgent().answer());
//        assertNotNull(step2Orchestration.nextAgent().answer());
//        assertNotNull(step3Orchestration.nextAgent().answer());
//
//        // The orchestrator should eventually recognize the claim as processed
//        // (though this depends on the AI's evaluation of the completion status)
//        System.out.println("=== Orchestrated Workflow Complete ===");
//        System.out.println("Total orchestration steps: 4");
//        System.out.println("All agents executed under orchestration guidance");
//    }



    @Test
    public void testHITLFeedbackProcessingApproval() {
        String sessionId = UUID.randomUUID().toString();

        // Use AgentRegistry to get available agents
        var agentRegistry = testKit.getAgentRegistry();
        var workerAgents = agentRegistry.agentsWithRole("worker");

        List<String> participantNames = workerAgents.stream()
                .map(agent -> agent.id())
                .toList();

        String teamDescription = workerAgents.stream()
                .map(agent -> agent.id() + ": " + agent.description())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("No agents available");

        // Simulate HITL feedback for approval scenario
        HITLFeedbackRequest request = new HITLFeedbackRequest(
            "CLM-2024-006",
            "Complex orthodontic claim with unusual procedure combinations requiring manual review",
            "After reviewing the patient's medical history and treatment plan, I approve this claim. The procedures are medically necessary and covered under the enhanced orthodontic plan. Proceed with payment calculation using 80% coverage rate.",
            teamDescription,
            participantNames,
            3
        );

        var result = componentClient
                .forAgent()
                .inSession(sessionId)
                .method(HITLFeedbackProcessingAgent::processHITLFeedback)
                .invoke(request);

        // Verify result structure
        assertNotNull(result);
        assertNotNull(result.isClaimProcessed());
        assertNotNull(result.isInLoop());
        assertNotNull(result.isProgressBeingMade());
        assertNotNull(result.isHITL());
        assertNotNull(result.nextAgent());
        assertNotNull(result.instruction());

        // Human approval should enable progress
        assertTrue(result.isProgressBeingMade().answer(), "Should be making progress after human approval");

        // Should not require additional HITL after approval
        assertFalse(result.isHITL().answer(), "Should not require additional HITL after human approval");

        // Should route to adjudication for payment calculation
        String nextAgent = result.nextAgent().answer();
        assertNotNull(nextAgent);
        assertTrue(participantNames.contains(nextAgent), "Next agent should be a valid agent");

        // Instruction should incorporate human feedback
        String instruction = result.instruction().answer();
        assertNotNull(instruction);
        assertTrue(instruction.toLowerCase().contains("80%") || instruction.toLowerCase().contains("payment")
                  || instruction.toLowerCase().contains("coverage"),
                  "Instruction should incorporate human feedback about coverage");

        System.out.println("=== HITL Approval Feedback Test ===");
        System.out.println("Human feedback processed successfully");
        System.out.println("Next agent: " + nextAgent);
        System.out.println("Instruction: " + instruction);
        System.out.println("Progress being made: " + result.isProgressBeingMade().answer());
        System.out.println("Additional HITL required: " + result.isHITL().answer());
    }

    @Test
    public void testHITLFeedbackProcessingRejection() {
        String sessionId = UUID.randomUUID().toString();

        // Use AgentRegistry to get available agents
        var agentRegistry = testKit.getAgentRegistry();
        var workerAgents = agentRegistry.agentsWithRole("worker");

        List<String> participantNames = workerAgents.stream()
                .map(agent -> agent.id())
                .toList();

        String teamDescription = workerAgents.stream()
                .map(agent -> agent.id() + ": " + agent.description())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("No agents available");

        // Simulate HITL feedback for rejection scenario
        HITLFeedbackRequest request = new HITLFeedbackRequest(
            "CLM-2024-007",
            "Processing loop detected - claim repeatedly rejected for incomplete documentation",
            "After investigation, I found the provider repeatedly submitted incomplete forms missing required pre-authorization. This claim should be denied due to lack of proper pre-authorization documentation. No payment should be processed.",
            teamDescription,
            participantNames,
            4
        );

        var result = componentClient
                .forAgent()
                .inSession(sessionId)
                .method(HITLFeedbackProcessingAgent::processHITLFeedback)
                .invoke(request);

        // Verify result structure
        assertNotNull(result);

        // Human rejection should indicate final processing
        assertTrue(result.isClaimProcessed().answer() || result.isProgressBeingMade().answer(),
                  "Should indicate final decision or progress toward denial");

        // Should not be in loop after human decision
        assertFalse(result.isInLoop().answer(), "Should not be in loop after human intervention");

        // Should not require additional HITL after clear rejection
        assertFalse(result.isHITL().answer(), "Should not require additional HITL after human rejection");

        // Instruction should incorporate rejection reasoning
        String instruction = result.instruction().answer();
        assertNotNull(instruction);
        assertTrue(instruction.toLowerCase().contains("den") || instruction.toLowerCase().contains("reject")
                  || instruction.toLowerCase().contains("no payment"),
                  "Instruction should incorporate human rejection decision");

        System.out.println("=== HITL Rejection Feedback Test ===");
        System.out.println("Human feedback processed successfully");
        System.out.println("Next agent: " + result.nextAgent().answer());
        System.out.println("Instruction: " + instruction);
        System.out.println("Claim processed: " + result.isClaimProcessed().answer());
        System.out.println("Additional HITL required: " + result.isHITL().answer());
    }

    @Test
    public void testHITLFeedbackProcessingRequestMoreInfo() {
        String sessionId = UUID.randomUUID().toString();

        // Use AgentRegistry to get available agents
        var agentRegistry = testKit.getAgentRegistry();
        var workerAgents = agentRegistry.agentsWithRole("worker");

        List<String> participantNames = workerAgents.stream()
                .map(agent -> agent.id())
                .toList();

        String teamDescription = workerAgents.stream()
                .map(agent -> agent.id() + ": " + agent.description())
                .reduce((a, b) -> a + "\n" + b)
                .orElse("No agents available");

        // Simulate HITL feedback requesting additional information
        HITLFeedbackRequest request = new HITLFeedbackRequest(
            "CLM-2024-008",
            "High-value orthodontic claim exceeding automated approval threshold",
            "I need additional information before making a decision. Please obtain updated X-rays from the last 6 months and a treatment progress report from the orthodontist. Once this documentation is provided, re-route to vetting for policy compliance check.",
            teamDescription,
            participantNames,
            2
        );

        var result = componentClient
                .forAgent()
                .inSession(sessionId)
                .method(HITLFeedbackProcessingAgent::processHITLFeedback)
                .invoke(request);

        // Verify result structure
        assertNotNull(result);

        // Should not be fully processed yet - need more info
        assertFalse(result.isClaimProcessed().answer(), "Should not be fully processed - additional info needed");

        // Should be making progress toward resolution
        assertTrue(result.isProgressBeingMade().answer(), "Should be making progress with clear next steps");

        // Might require additional HITL after info is gathered, or might route back to automated processing
        // This depends on the AI's interpretation of the human feedback

        // Instruction should specify what information is needed
        String instruction = result.instruction().answer();
        assertNotNull(instruction);
        assertTrue(instruction.toLowerCase().contains("x-ray") || instruction.toLowerCase().contains("documentation")
                  || instruction.toLowerCase().contains("information") || instruction.toLowerCase().contains("report"),
                  "Instruction should mention required additional information");

        System.out.println("=== HITL Request More Info Feedback Test ===");
        System.out.println("Human feedback processed successfully");
        System.out.println("Next agent: " + result.nextAgent().answer());
        System.out.println("Instruction: " + instruction);
        System.out.println("Claim processed: " + result.isClaimProcessed().answer());
        System.out.println("Progress being made: " + result.isProgressBeingMade().answer());
        System.out.println("Additional HITL required: " + result.isHITL().answer());
    }

}