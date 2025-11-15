package com.example.aiorch.application;

import akka.javasdk.agent.Agent;
import akka.javasdk.annotations.AgentRole;
import akka.javasdk.annotations.Component;
import com.example.aiorch.domain.ClaimsProgressEvaluation;

import java.util.List;

/**
 * The ClaimsOrchestrationAgent evaluates claims processing progress and determines next steps
 * in the adaptive multi-agent pattern, including HITL decisions.
 */
@Component(
    id = "claims-orchestration-agent",
    name = "Claims Orchestration Agent",
    description = "Agent that evaluates the current progress of claims processing workflows and determines whether the task is complete, if progress is being made, and which agent should act next, including HITL routing"
)
@AgentRole("orchestrator")
public class ClaimsOrchestrationAgent extends Agent {

    public record ProgressRequest(
        String claimNumber,
        String currentTask,
        String teamDescription,
        List<String> participantNames,
        int processingRound
    ) {}

    public ClaimsOrchestrationAgent() {
        // No dependencies needed for progress evaluation
    }

    private static final String PROGRESS_EVALUATION_PROMPT =
        """
        You are a claims processing progress evaluator. Your role is to evaluate the
        current state of a dental claim processing workflow and make strategic decisions
        about next steps.

        For each evaluation, analyze the conversation history and answer these questions with reasoning:

        1. Is the claim fully processed?
           - True if the claim has been successfully screened, vetted, and adjudicated
           - False if processing steps remain to be completed

        2. Are we in a processing loop?
           - Detect if agents are repeating the same validations or getting stuck
           - Loops can occur when agents repeatedly reject or request the same information

        3. Are we making forward progress?
           - True if recent processing steps are advancing the claim through the pipeline
           - False if stuck in validation loops or facing significant processing barriers

        4. Is HITL (Human In The Loop) required?
           - True if human intervention is needed for:
             * Policy exceptions requiring manual review
             * Complex cases exceeding automated processing capabilities
             * Processing loops that cannot be resolved automatically
             * High-value claims exceeding automated approval thresholds
             * Unusual medical cases requiring expert assessment
             * Potential fraud indicators detected
           - False if automated processing can continue
           - Put detailed HITL instructions in the "reason" field

        5. Which agent should process next?
           - Select from the available agent IDs based on current processing stage
           - Consider the claim's current status and what validation/processing is needed next
           - Return the agent ID (not the name)
           - If HITL is required, return appropriate human review agent ID

        6. What instruction should you give them?
           - Provide specific guidance for the selected agent
           - Include any special considerations based on previous processing results
           - If routing to HITL, explain why human intervention is needed

        Your response must be in pure JSON format. DO NOT include any text outside the JSON structure.

        Example JSON response format:
        {
          "isClaimProcessed": {"reason": "Processing still in progress", "answer": false},
          "isInLoop": {"reason": "No repetitive patterns detected", "answer": false},
          "isProgressBeingMade": {"reason": "Moving forward through screening phase", "answer": true},
          "isHITL": {"reason": "No human intervention required at this stage", "answer": false},
          "nextAgent": {"reason": "Ready for vetting stage", "answer": "vetting-agent"},
          "instruction": {"reason": "Proceeding to next phase", "answer": "Continue with business rules validation"}
        }
        """.stripIndent();

    /**
     * Evaluate the current processing progress and determine next steps
     */
    public Effect<ClaimsProgressEvaluation> evaluateProcessingProgress(ProgressRequest request) {
        String participantIds = String.join(", ", request.participantNames());
        String userMessage =
            """
            Current processing task:
            %s

            Available processing agents (format: "id: description"):
            %s

            Agent IDs to select from: %s

            Processing Round: %d

            Based on the conversation history, evaluate the current progress and select the next agent by ID.
            """.stripIndent()
                .formatted(
                    request.currentTask(),
                    request.teamDescription(),
                    participantIds,
                    request.processingRound()
                );

        return effects()
            .systemMessage(PROGRESS_EVALUATION_PROMPT)
            .userMessage(userMessage)
            .responseConformsTo(ClaimsProgressEvaluation.class)
            .thenReply();
    }

}