package com.example.channelbpm.application;

import akka.javasdk.annotations.Component;
import akka.javasdk.annotations.Consume;
import akka.javasdk.client.ComponentClient;
import akka.javasdk.consumer.Consumer;
import com.example.api.ClaimProcessingEvent;
import com.example.api.ProcessingStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Component(id = "ai-orch-consumer")
@Consume.FromServiceStream(
        service = "ai-orchestrator",
        id = "ai-orchestrator-events" )
public class AIOrchestratorConsumer extends Consumer {

  private static final Logger logger = LoggerFactory.getLogger(AIOrchestratorConsumer.class);

  private final ComponentClient componentClient;

  public AIOrchestratorConsumer(ComponentClient componentClient) {
    this.componentClient = componentClient;
  }

  public Effect onEvent(ClaimProcessingEvent event) {
      try {
          return switch (event) {
              case ClaimProcessingEvent.ClaimProcessingStateUpdated updated -> {

                  componentClient.forWorkflow(updated.claimId())
                          .method(ClaimBPMWorkflow::notifyStatusUpdate)
                          .invoke(updated.newStatus());

                  yield effects().done();
              }
              case ClaimProcessingEvent.HITLFeedbackRequired hitl -> {
                  componentClient.forWorkflow(hitl.claimId())
                          .method(ClaimBPMWorkflow::requireHITL)
                          .invoke(hitl.question());

                  yield effects().done();
              }
          };
      }catch (Exception e) {
          logger.error(e.getMessage(), e);
          return effects().done();
      }
  }
}
