package com.example.aiorch.api;

import akka.http.javadsl.model.HttpResponse;
import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.annotations.http.Post;
import akka.javasdk.http.HttpResponses;
import com.example.api.DentalClaim;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * HTTP endpoint for receiving claim submissions and HITL feedback from the BPM system.
 */
@HttpEndpoint("/claims")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class ClaimProcessingEndpoint {

    private static final Logger logger = LoggerFactory.getLogger(ClaimProcessingEndpoint.class);

    /**
     * Receives a claim submission from the BPM system and initiates processing.
     */
    @Post("/{claimId}/submit")
    public HttpResponse submitClaim(String claimId, DentalClaim claim) {
        logger.info("Received claim submission for claim ID: {}", claimId);

        // TODO: Start the claim processing workflow
        // This will be implemented when we create the ClaimProcessingWorkflow
        // For now, just acknowledge receipt

      return HttpResponses.created();
    }

    /**
     * Receives HITL feedback from the BPM system.
     */
    @Post("/{claimId}/hitl-feedback")
    public HttpResponse submitHITLFeedback(String claimId, HITLFeedbackRequest request) {
        logger.info("Received HITL feedback for claim ID: {}, feedback: {}", claimId, request.feedback());

        // TODO: Resume the claim processing workflow with the feedback
        // This will be implemented when we create the ClaimProcessingWorkflow

        return HttpResponses.ok();
    }


    /**
     * Request record for HITL feedback
     */
    public record HITLFeedbackRequest(
        String claimId,
        String feedback
    ) {}
}
