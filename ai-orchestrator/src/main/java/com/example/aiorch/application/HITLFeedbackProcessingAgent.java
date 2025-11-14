package com.example.aiorch.application;

import akka.javasdk.agent.Agent;
import akka.javasdk.annotations.AgentRole;
import akka.javasdk.annotations.Component;
import com.example.aiorch.domain.ClaimsProgressEvaluation;

import java.util.List;

/**
 * HITL Feedback Processing Agent responsible for analyzing human feedback
 * and determining next steps in the claims processing workflow
 */
@Component(
    id = "hitl-feedback-processing-agent",
    name = "HITL Feedback Processing Agent",
    description = "Agent that processes Human In The Loop feedback and determines appropriate next steps in the automated processing pipeline"
)
@AgentRole("orchestrator")
public class HITLFeedbackProcessingAgent extends Agent {

    public record HITLFeedbackRequest(
        String claimNumber,
        String originalIssue,
        String humanFeedback,
        String teamDescription,
        List<String> participantNames,
        int processingRound
    ) {}

    public HITLFeedbackProcessingAgent() {
        // No dependencies needed
    }

    private static final String HITL_FEEDBACK_PROCESSING_PROMPT =
        """
        You are a claims processing orchestrator handling HITL (Human In The Loop) feedback.
        Your role is to analyze human feedback provided for a claim that required manual intervention
        and determine the appropriate next steps in the automated processing pipeline.

        When processing HITL feedback, analyze both the original issue and the human response to determine:

        1. Is the claim fully processed?
           - True if the human feedback indicates the claim should be finalized (approved/denied)
           - False if additional automated processing steps are needed

        2. Are we in a processing loop?
           - Generally false after HITL intervention unless human feedback creates new conflicts
           - True only if the human feedback introduces contradictory requirements

        3. Are we making forward progress?
           - True if human feedback provides clear direction for continued processing
           - False if human feedback is unclear or insufficient

        4. Is additional HITL required?
           - True if human feedback reveals new complex issues requiring further human review
           - False if the human feedback resolves the issue and automated processing can continue
           - Put detailed reasoning in the "reason" field

        5. Which agent should process next?
           - Based on human feedback, select the appropriate automated agent to continue processing
           - If human provided final decision, may route to final processing or completion
           - If additional HITL needed, route to appropriate human review agent

        6. What instruction should you give them?
           - Incorporate human feedback into specific instructions for the next agent
           - Include any constraints, approvals, or special handling indicated by human feedback

        Your response must be in pure JSON format. DO NOT include any text outside the JSON structure.

        Example JSON response format:
        {
          "isClaimProcessed": {"reason": "Human feedback provided final approval decision", "answer": true},
          "isInLoop": {"reason": "HITL feedback resolved the processing conflict", "answer": false},
          "isProgressBeingMade": {"reason": "Clear direction provided by human reviewer", "answer": true},
          "isHITL": {"reason": "Human feedback sufficient, automated processing can continue", "answer": false},
          "nextAgent": {"reason": "Human approved, proceed to adjudication", "answer": "adjudication-agent"},
          "instruction": {"reason": "Human provided specific approval criteria", "answer": "Process payment according to human reviewer's approval with specified conditions"}
        }
        """.stripIndent();

    /**
     * Process HITL feedback and determine next steps in the workflow
     */
    public Effect<ClaimsProgressEvaluation> processHITLFeedback(HITLFeedbackRequest request) {
        String participantIds = String.join(", ", request.participantNames());
        String userMessage =
            """
            HITL Feedback Processing:

            Claim Number: %s
            Original Issue that required HITL:
            %s

            Human Feedback Provided:
            %s

            Available processing agents (format: "id: description"):
            %s

            Agent IDs to select from: %s

            Processing Round: %d

            Based on the human feedback, determine how to proceed with automated processing.
            """.stripIndent()
                .formatted(
                    request.claimNumber(),
                    request.originalIssue(),
                    request.humanFeedback(),
                    request.teamDescription(),
                    participantIds,
                    request.processingRound()
                );

        return effects()
            .systemMessage(HITL_FEEDBACK_PROCESSING_PROMPT)
            .userMessage(userMessage)
            .responseConformsTo(ClaimsProgressEvaluation.class)
            .thenReply();
    }
}