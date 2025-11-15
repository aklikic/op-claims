package com.example.aiorch.application;

import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.Component;
import akka.javasdk.annotations.Consume;
import akka.javasdk.annotations.Produce;
import akka.javasdk.consumer.Consumer;
import com.example.aiorch.domain.ClaimsProcessingState;
import com.example.api.ClaimProcessingEvent;
import com.example.api.ProcessingStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Consumer that subscribes to ClaimsProcessingWorkflow state changes for Service-to-Service Eventing.
 * This component receives notifications whenever the workflow state changes and maps them to
 * ClaimProcessingEvent for downstream processing and external system integrations.
 */
@Component(id = "claims-processing-state-consumer")
@Consume.FromWorkflow(ClaimsProcessingWorkflow.class)
@Produce.ServiceStream(id = "ai-orchestrator-events")
@Acl(allow = @Acl.Matcher(service = "*"))
public class ClaimsProcessingStateProducer extends Consumer {
    private static final Logger logger = LoggerFactory.getLogger(ClaimsProcessingStateProducer.class);

    /**
     * Handles updates to ClaimsProcessingState when the workflow state changes.
     * Maps the state to appropriate ClaimProcessingEvent and publishes for downstream consumption.
     */
    public Effect onUpdate(ClaimsProcessingState state) {
        String claimId = state.dentalClaim().claimMetadata().claimNumber();

        logger.info("Received claims processing state update for claim: {}, status: {}, round: {}", claimId, state.processingStatus(), state.processingRound());

        if(state.processingStatus() == ClaimsProcessingState.ProcessingStatus.UNDEFINED){
            logger.info("Received claims processing state update for claim: {} ignoring due to UNDEFINED status.", claimId);
            return effects().done();
        }

        // Map state to ClaimProcessingEvent based on processing status
        ClaimProcessingEvent event = mapStateToEvent(state);

        return effects()
            .produce(event);
    }

    /**
     * Maps ClaimsProcessingState to appropriate ClaimProcessingEvent
     */
    private ClaimProcessingEvent mapStateToEvent(ClaimsProcessingState state) {
        String claimId = messageContext().eventSubject().get();
        ClaimsProcessingState.ProcessingStatus domainStatus = state.processingStatus();

        // Handle HITL as special event type
        if (domainStatus == ClaimsProcessingState.ProcessingStatus.HITL) {
            return new ClaimProcessingEvent.HITLFeedbackRequired(
                claimId,
                state.hitlReason().orElse("Human intervention required for claim processing")
            );
        }

        // Map domain ProcessingStatus to API ProcessingStatus
        ProcessingStatus apiStatus = mapDomainStatusToApiStatus(domainStatus);

        return new ClaimProcessingEvent.ClaimProcessingStateUpdated(claimId, apiStatus);
    }

    /**
     * Maps domain ProcessingStatus to API ProcessingStatus
     */
    private ProcessingStatus mapDomainStatusToApiStatus(ClaimsProcessingState.ProcessingStatus domainStatus) {
        return switch (domainStatus) {
            case UNDEFINED, FAILED -> ProcessingStatus.FAILED;
            case    SCREENING -> ProcessingStatus.SCREENING;
            case   VETTING -> ProcessingStatus.VETTING;
            case    ADJUDICATION -> ProcessingStatus.ADJUDICATION;

            case HITL -> ProcessingStatus.HITL_REQUIRED;

            case HITL_FEEDBACK_RECEIVED -> ProcessingStatus.HITL_SUBMITTED;

            case COMPLETED -> ProcessingStatus.COMPLETED;

        };
    }
}