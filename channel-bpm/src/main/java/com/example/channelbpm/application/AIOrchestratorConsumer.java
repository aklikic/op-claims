package com.example.channelbpm.application;

import akka.javasdk.client.ComponentClient;
import akka.javasdk.consumer.Consumer;
import com.example.api.ClaimProcessingEvent;
import com.example.channelbpm.domain.ProcessingStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


//@Component(id = "ai-orch-consumer")
public class AIOrchestratorConsumer extends Consumer {

  private static final Logger logger = LoggerFactory.getLogger(AIOrchestratorConsumer.class);

  private final ComponentClient componentClient;

  public AIOrchestratorConsumer(ComponentClient componentClient) {
    this.componentClient = componentClient;
  }

  public Effect onEvent(ClaimProcessingEvent event) {
    return switch (event) {
      case ClaimProcessingEvent.ClaimProcessingStateUpdated updated -> {
        var newStatus = switch (updated.newState()) {
          case PROCESSING -> ProcessingStatus.PROCESSING;
          case COMPLETED -> ProcessingStatus.COMPLETED;
        };

        componentClient.forWorkflow(updated.claimId())
          .method(ClaimBPMWorkflow::notifyStatusUpdate)
          .invoke(newStatus);

        yield effects().done();
      }
      case ClaimProcessingEvent.HITLFeedbackRequired hitl -> {
        componentClient.forWorkflow(hitl.claimId())
          .method(ClaimBPMWorkflow::requireHITL)
          .invoke(hitl.question());

        yield effects().done();
      }
    };
  }
}
