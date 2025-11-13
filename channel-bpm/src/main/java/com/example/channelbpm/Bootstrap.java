package com.example.channelbpm;

import akka.javasdk.DependencyProvider;
import akka.javasdk.ServiceSetup;
import akka.javasdk.annotations.Setup;
import com.example.channelbpm.application.AiOrchestratorClient;
import com.example.channelbpm.infrastructure.MockedAiOrchestratorClient;

@Setup
public class Bootstrap implements ServiceSetup {


  @Override
  public DependencyProvider createDependencyProvider() {
    return new DependencyProvider() {
      @Override
      public <T> T getDependency(Class<T> aClass) {
        if (aClass == AiOrchestratorClient.class) {
          return (T) new MockedAiOrchestratorClient();
        }
        throw new IllegalStateException("Can't inject " + aClass);
      }
    };
  }
}
