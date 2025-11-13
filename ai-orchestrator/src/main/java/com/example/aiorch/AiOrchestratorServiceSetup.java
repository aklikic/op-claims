package com.example.aiorch;

import akka.javasdk.DependencyProvider;
import akka.javasdk.ServiceSetup;
import akka.javasdk.annotations.Setup;
import com.example.aiorch.application.tools.ClaimsHistoryService;
import com.example.aiorch.application.tools.PolicyDetailsService;
import com.example.aiorch.application.tools.ProviderVerificationService;

/**
 * Service setup class for AI Orchestrator that configures dependency injection
 */
@Setup
public class AiOrchestratorServiceSetup implements ServiceSetup {

    @Override
    public DependencyProvider createDependencyProvider() {
        // Create instances of external tool services
        var providerVerificationService = new ProviderVerificationService();
        var claimsHistoryService = new ClaimsHistoryService();
        var policyDetailsService = new PolicyDetailsService();

        return new DependencyProvider() {
            @SuppressWarnings("unchecked")
            @Override
            public <T> T getDependency(Class<T> clazz) {
                if (clazz == ProviderVerificationService.class) {
                    return (T) providerVerificationService;
                } else if (clazz == ClaimsHistoryService.class) {
                    return (T) claimsHistoryService;
                } else if (clazz == PolicyDetailsService.class) {
                    return (T) policyDetailsService;
                } else {
                    throw new IllegalArgumentException("Unknown dependency type: " + clazz);
                }
            }
        };
    }
}