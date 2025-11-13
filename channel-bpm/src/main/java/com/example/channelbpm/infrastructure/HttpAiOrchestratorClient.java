package com.example.channelbpm.infrastructure;

import akka.javasdk.http.HttpClient;
import akka.javasdk.http.HttpClientProvider;
import com.example.api.DentalClaim;
import com.example.channelbpm.application.AiOrchestratorClient;
import com.example.channelbpm.domain.HITLFeedback;

public class HttpAiOrchestratorClient implements AiOrchestratorClient {

  private final HttpClient httpClient;

  public HttpAiOrchestratorClient(HttpClientProvider httpClient) {
    this.httpClient = httpClient.httpClientFor("http://api.open-notify.org");
  }

  @Override
  public void submitClaim(String claimId, DentalClaim dentalClaim) {
    //TODO
  }

  @Override
  public void submitFeedback(HITLFeedback feedback) {
    //TODO
  }
}
