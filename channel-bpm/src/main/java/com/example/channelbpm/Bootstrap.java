package com.example.channelbpm;

import akka.javasdk.DependencyProvider;
import akka.javasdk.ServiceSetup;
import akka.javasdk.annotations.Setup;
import akka.javasdk.http.HttpClientProvider;
import com.example.channelbpm.application.AiOrchestratorClient;
import com.example.channelbpm.infrastructure.HttpAiOrchestratorClient;
import com.example.channelbpm.infrastructure.MockedAiOrchestratorClient;

@Setup
public class Bootstrap implements ServiceSetup {
 private final AiOrchestratorClient aiOrchestratorClient;

    public Bootstrap(HttpClientProvider httpClientProvider) {
        this.aiOrchestratorClient = new HttpAiOrchestratorClient(httpClientProvider);
    }

    @Override
  public DependencyProvider createDependencyProvider() {
    return new DependencyProvider() {
      @Override
      public <T> T getDependency(Class<T> aClass) {
        if (aClass == AiOrchestratorClient.class) {
          return (T) aiOrchestratorClient;
        }
        throw new IllegalStateException("Can't inject " + aClass);
      }
    };
  }
}
