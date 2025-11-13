package com.example.aiorch;

import akka.javasdk.DependencyProvider;
import akka.javasdk.ServiceSetup;
import akka.javasdk.annotations.Setup;
import com.example.aiorch.application.tools.BenefitCalculationService;
import com.example.aiorch.application.tools.ClaimsHistoryService;
import com.example.aiorch.application.tools.CoordinationOfBenefitsService;
import com.example.aiorch.application.tools.PaymentHistoryService;
import com.example.aiorch.application.tools.PolicyDetailsService;
import com.example.aiorch.application.tools.ProviderVerificationService;

/**
 * Service setup class for AI Orchestrator that configures dependency injection
 */
@Setup
public class Bootstrap implements ServiceSetup {

    @Override
    public DependencyProvider createDependencyProvider() {
        // Create instances of external tool services for vetting
        var providerVerificationService = new ProviderVerificationService();
        var claimsHistoryService = new ClaimsHistoryService();
        var policyDetailsService = new PolicyDetailsService();

        // Create instances of external tool services for adjudication
        var benefitCalculationService = new BenefitCalculationService();
        var paymentHistoryService = new PaymentHistoryService();
        var coordinationOfBenefitsService = new CoordinationOfBenefitsService();

        return new DependencyProvider() {
            @SuppressWarnings("unchecked")
            @Override
            public <T> T getDependency(Class<T> clazz) {
                // Vetting agent dependencies
                if (clazz == ProviderVerificationService.class) {
                    return (T) providerVerificationService;
                } else if (clazz == ClaimsHistoryService.class) {
                    return (T) claimsHistoryService;
                } else if (clazz == PolicyDetailsService.class) {
                    return (T) policyDetailsService;
                // Adjudication agent dependencies
                } else if (clazz == BenefitCalculationService.class) {
                    return (T) benefitCalculationService;
                } else if (clazz == PaymentHistoryService.class) {
                    return (T) paymentHistoryService;
                } else if (clazz == CoordinationOfBenefitsService.class) {
                    return (T) coordinationOfBenefitsService;
                } else {
                    throw new IllegalArgumentException("Unknown dependency type: " + clazz);
                }
            }
        };
    }
}