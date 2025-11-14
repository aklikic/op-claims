package com.example.channelbpm;

import akka.javasdk.DependencyProvider;
import akka.javasdk.ServiceSetup;
import akka.javasdk.annotations.Setup;
import akka.javasdk.http.HttpClientProvider;
import com.example.channelbpm.application.AiOrchestratorClient;
import com.example.channelbpm.infrastructure.HttpAiOrchestratorClient;

@Setup
public class Bootstrap implements ServiceSetup {

  private final HttpClientProvider httpClientProvider;

  public Bootstrap(HttpClientProvider httpClientProvider) {
    this.httpClientProvider = httpClientProvider;
  }

  @Override
  public DependencyProvider createDependencyProvider() {
    return new DependencyProvider() {
      @Override
      public <T> T getDependency(Class<T> aClass) {
        if (aClass == AiOrchestratorClient.class) {
          return (T) new HttpAiOrchestratorClient(httpClientProvider);
        }
        throw new IllegalStateException("Can't inject " + aClass);
      }
    };
  }
}
