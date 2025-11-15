package com.example.aiorch.api;

import akka.http.javadsl.model.HttpResponse;
import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.Get;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.annotations.http.Post;
import akka.javasdk.client.ComponentClient;
import akka.javasdk.http.HttpResponses;
import com.example.aiorch.application.ClaimsProcessingWorkflow;
import com.example.aiorch.domain.ClaimsProcessingState;
import com.example.api.DentalClaim;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * HTTP endpoint for receiving claim submissions and HITL feedback from the BPM system.
 */
@HttpEndpoint("/claims")
@Acl(allow = @Acl.Matcher(service = "*"))
//@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class ClaimProcessingEndpoint {

    private static final Logger logger = LoggerFactory.getLogger(ClaimProcessingEndpoint.class);

    private final ComponentClient componentClient;

    public ClaimProcessingEndpoint(ComponentClient componentClient) {
        this.componentClient = componentClient;
    }

    /**
     * Receives a claim submission from the BPM system and initiates processing.
     */
    @Post("/{claimId}/submit")
    public HttpResponse submitClaim(String claimId, DentalClaim claim) {
        logger.info("Received claim submission for claim ID: {}", claimId);
        var res = componentClient.forWorkflow(claimId)
                .method(ClaimsProcessingWorkflow::startProcessing)
                .invoke(claim);
        return HttpResponses.ok(res);
    }

    /**
     * Receives HITL feedback from the BPM system.
     */
    @Post("/{claimId}/hitl-feedback")
    public HttpResponse submitHITLFeedback(String claimId, HITLFeedbackRequest request) {
        logger.info("Received HITL feedback for claim ID: {}, feedback: {}", claimId, request.feedback());

        var res = componentClient.forWorkflow(claimId)
                .method(ClaimsProcessingWorkflow::processHITLFeedback)
                .invoke(request.feedback());

        return HttpResponses.ok(res);
    }

    @Get("/{claimId}")
    public HttpResponse getClaim(String claimId) {
        logger.info("Received claim request for claim ID: {}", claimId);
        var res = componentClient.forWorkflow(claimId)
                .method(ClaimsProcessingWorkflow::getWorkflowState)
                .invoke();
        if(res.processingStatus() != ClaimsProcessingState.ProcessingStatus.UNDEFINED) {
            return HttpResponses.notFound(claimId);
        }
        return HttpResponses.ok(res);
    }


    /**
     * Request record for HITL feedback
     */
    public record HITLFeedbackRequest(
        String claimId,
        String feedback
    ) {}
}
