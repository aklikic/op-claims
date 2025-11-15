package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.testkit.TestKitSupport;
import akka.util.ByteString;
import com.example.aiorch.application.ClaimsOrchestrationAgent.ProgressRequest;
import com.example.aiorch.application.HITLFeedbackProcessingAgent.HITLFeedbackRequest;
import com.example.aiorch.domain.AdjudicationResult;
import com.example.aiorch.domain.ClaimsProgressEvaluation;
import com.example.aiorch.domain.ScreeningResult;
import com.example.aiorch.domain.VettingResult;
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
public class ClaimsOrchestrationWithHITLTest extends TestKitSupport {

    @Test
    public void testFullWorkflowIntegrationWithRegistry() throws IOException {

        // Load actual dental claim for realistic testing
        byte[] claimBytes = Files.readAllBytes(Path.of("../data/sample_dental_claim.json"));
        ByteString claimByteString = ByteString.fromArray(claimBytes);
        DentalClaim claim = JsonSupport.decodeJson(DentalClaim.class, claimByteString);

        String sessionId = UUID.randomUUID().toString();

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

        System.out.println("=== Full Workflow Integration Test ===");
        System.out.println("Discovered agents: " + participantNames);

        // Initialize workflow state variables with proper types
        String currentTask = "Initial processing of dental claim: " + claim.serviceDetails().procedures().size() +
                " procedures, total amount: $" + claim.financial().totalCharges();
        ScreeningResult screeningResult = null;
        VettingResult vettingResult = null;
        AdjudicationResult adjudicationResult = null;


        // STEP 1: Initial orchestration - determine which agent should start
        ProgressRequest initialRequest = new ProgressRequest(
                claim.claimMetadata().claimNumber(),
                currentTask,
                teamDescription,
                participantNames,
                1
        );
        int processingRound = 1;
        ClaimsProgressEvaluation claimorHitlProcessEvaluation = evaluateProcessingProgress(initialRequest, sessionId, processingRound);
        while(!claimorHitlProcessEvaluation.isInLoop().answer()){
            claimorHitlProcessEvaluation =  process(claimorHitlProcessEvaluation,claim,sessionId,teamDescription,participantNames,processingRound++);
            System.out.println("isClaimProcessed: "+claimorHitlProcessEvaluation.isClaimProcessed().answer()+";isInLoop: "+claimorHitlProcessEvaluation.isInLoop().answer()+";isProgressBeingMade: "+claimorHitlProcessEvaluation.isProgressBeingMade().answer()+";isHITL: "+claimorHitlProcessEvaluation.isHITL().answer());
            if(claimorHitlProcessEvaluation.isClaimProcessed().answer()){
                break;
            }
        }
        System.out.println("isClaimProcessed: "+claimorHitlProcessEvaluation.isClaimProcessed()+";isInLoop: "+claimorHitlProcessEvaluation.isInLoop()+";isProgressBeingMade: "+claimorHitlProcessEvaluation.isProgressBeingMade()+";isHITL: "+claimorHitlProcessEvaluation.isHITL());
        assertTrue(claimorHitlProcessEvaluation.isClaimProcessed().answer());


    }

    private ClaimsProgressEvaluation process(ClaimsProgressEvaluation claimorHitlProcessEvaluation, DentalClaim claim, String sessionId, String teamDescription, List<String> participantNames, int processingRound){
        if(claimorHitlProcessEvaluation.isHITL().answer()){
            claimorHitlProcessEvaluation = processHITLFeedback(claimorHitlProcessEvaluation,claim,sessionId,teamDescription,participantNames,processingRound);
            if(claimorHitlProcessEvaluation.isProgressBeingMade().answer()) {
                claimorHitlProcessEvaluation = nextStep(claimorHitlProcessEvaluation, claim, sessionId, teamDescription, participantNames, processingRound);
            }
        } else {
            if(claimorHitlProcessEvaluation.isProgressBeingMade().answer()) {
                claimorHitlProcessEvaluation = nextStep(claimorHitlProcessEvaluation, claim, sessionId, teamDescription, participantNames, processingRound);
            }
        }
        return claimorHitlProcessEvaluation;
    }


    private ClaimsProgressEvaluation evaluateProcessingProgress(ProgressRequest request, String sessionId, int processingRound) {
        var step1Orchestration = componentClient
                .forAgent()
                .inSession(sessionId + "-orchestration")
                .method(ClaimsOrchestrationAgent::evaluateProcessingProgress)
                .invoke(request);

        assertNotNull(step1Orchestration);
        System.out.println("STEP "+processingRound+" - Initial Orchestration: Next agent = " + step1Orchestration.nextAgent().answer());
        System.out.println("HITL required: " + step1Orchestration.isHITL().answer());
        System.out.println("HITL reasoning: " + step1Orchestration.isHITL().reason());
        System.out.println("Instruction: " + step1Orchestration.instruction().answer());
        return step1Orchestration;
    }

    private ClaimsProgressEvaluation processHITLFeedback(ClaimsProgressEvaluation claimProcessEvaluation, DentalClaim claim, String sessionId, String teamDescription, List<String> participantNames, int processingRound) {
        System.out.println("⚠️  HITL required: " + claimProcessEvaluation.isHITL().reason());

        // MOCK HUMAN RESPONSE - Simulate what a human reviewer would say
//        String mockHumanResponse = "I reviewed the dental claim for $" + claim.financial().totalCharges() +
//                " with " + claim.serviceDetails().procedures().size() + " procedures. " +
//                "The claim appears valid for routine dental work. I approve processing with standard coverage rates. " +
//                "Please continue with vetting to verify provider credentials and policy compliance.";


        String mockHumanResponse = "I have reviewed the HITL and you may consider this approved and feel free to continue with the processing ";
        System.out.println("Mocking HITL feedback: " + mockHumanResponse);

        HITLFeedbackRequest hitlRequest = new HITLFeedbackRequest(
                claim.claimMetadata().claimNumber(),
                claimProcessEvaluation.isHITL().reason(), // Original HITL issue
                mockHumanResponse, // Mocked human decision
                teamDescription,
                participantNames,
                processingRound
        );

        var hitlResult = componentClient
                .forAgent()
                .inSession(sessionId + "-hitl")
                .method(HITLFeedbackProcessingAgent::processHITLFeedback)
                .invoke(hitlRequest);

        System.out.println("- AI interpreted - Claim processed: " + hitlResult.isClaimProcessed().answer());
        System.out.println("- AI interpreted - Progress being made: " + hitlResult.isProgressBeingMade().answer());
        System.out.println("- AI interpreted - Additional HITL required: " + hitlResult.isHITL().answer());
        System.out.println("- AI interpreted - Next agent: " + hitlResult.nextAgent().answer());
        System.out.println("- AI interpreted - Instructions: " + hitlResult.instruction().answer());

        return hitlResult;
    }

    private ClaimsProgressEvaluation nextStep(ClaimsProgressEvaluation claimOrHitlProcessEvaluation, DentalClaim claim, String sessionId, String teamDescription, List<String> participantNames, int processingRound) {
        ScreeningResult screeningResult = null;
        VettingResult vettingResult = null;
        AdjudicationResult adjudicationResult = null;
        String currentTask = null;
        if (claimOrHitlProcessEvaluation.nextAgent().answer().contains("screening")) {
            // Continue with screening as human directed
            screeningResult = componentClient
                    .forAgent()
                    .inSession(sessionId + "-screening")
                    .method(ScreeningAgent::screenClaim)
                    .invoke(claim);
            currentTask = "Screening completed with status: " + screeningResult.screeningStatus() +
                    " (after human approval). Ready for next processing step.";
            System.out.println("STEP "+processingRound+" - Screening result : " + screeningResult.screeningStatus());
        } else if (claimOrHitlProcessEvaluation.nextAgent().answer().contains("vetting")) {
            // Skip screening, go directly to vetting as human directed
            vettingResult = componentClient
                    .forAgent()
                    .inSession(sessionId + "-vetting")
                    .method(VettingAgent::vetClaim)
                    .invoke(claim);
            currentTask = "Vetting completed with status: " + vettingResult.overallStatus() +
                    " (after human approval). Ready for next processing step.";
            System.out.println("STEP "+processingRound+" - Vetting result : " + vettingResult.overallStatus());
        } else  if (claimOrHitlProcessEvaluation.nextAgent().answer().contains("adjudication")) {
            adjudicationResult = componentClient
                    .forAgent()
                    .inSession(sessionId + "-adjudication")
                    .method(AdjudicationAgent::adjudicateClaim)
                    .invoke(claim);
            currentTask = "Adjudication completed with decision: " + adjudicationResult.adjudicationStatus() +
                    ". All processing steps completed.";
            System.out.println("STEP "+processingRound+" - Adjudication result: " + adjudicationResult.adjudicationStatus());
        }

        ProgressRequest finalRequest = new ProgressRequest(
                claim.claimMetadata().claimNumber(),
                currentTask,
                teamDescription,
                participantNames,
                processingRound
        );
        return evaluateProcessingProgress(finalRequest,sessionId,processingRound);

    }

}