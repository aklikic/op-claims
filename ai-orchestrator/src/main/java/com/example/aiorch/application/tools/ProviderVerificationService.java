package com.example.aiorch.application.tools;

import akka.javasdk.JsonSupport;
import akka.javasdk.annotations.Description;
import akka.javasdk.annotations.FunctionTool;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * External service for provider verification and credential validation
 */
public class ProviderVerificationService {
    public static AtomicBoolean called = new AtomicBoolean(false);

    @FunctionTool(description = "Verify provider credentials including NPI validation, license status, and network participation")
    public String verifyProvider(
        @Description("The provider's NPI number to verify") String npi,
        @Description("The state where provider is licensed") String state
    ) {
        called.set(true);
        // Mock implementation returning realistic verification data
        ProviderVerificationResult result = switch (npi) {
            case "1234567890" -> new ProviderVerificationResult(
                true,
                npi,
                "Dr. Robert Chen",
                "DDS",
                new LicenseInfo(true, "LIC123456", "Illinois", LocalDate.of(2025, 12, 31)),
                new NetworkInfo(true, "PPO", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)),
                List.of(),
                "Active provider in good standing",
                5
            );

            case "9876543210" -> new ProviderVerificationResult(
                true,
                npi,
                "Dr. Maria Rodriguez",
                "DDS, MS",
                new LicenseInfo(true, "LIC789123", "Illinois", LocalDate.of(2025, 8, 15)),
                new NetworkInfo(true, "HMO", LocalDate.of(2024, 2, 1), LocalDate.of(2024, 12, 31)),
                List.of(),
                "Specialist provider with excellent standing",
                9
            );

            case "1111111111" -> new ProviderVerificationResult(
                false,
                npi,
                "Dr. Invalid Provider",
                "DDS",
                new LicenseInfo(false, "EXPIRED123", "Florida", LocalDate.of(2023, 6, 30)),
                new NetworkInfo(false, "", null, null),
                List.of("License expired", "Not in network"),
                "Provider license expired and not in current network",
                1
            );

            case "0000000000" -> new ProviderVerificationResult(
                false,
                npi,
                null,
                null,
                new LicenseInfo(false, null, null, null),
                new NetworkInfo(false, "", null, null),
                List.of("Invalid NPI format", "Provider not found"),
                "NPI not found in national provider database",
                0
            );

            default -> new ProviderVerificationResult(
                true,
                npi,
                "Dr. Generic Provider",
                "DDS",
                new LicenseInfo(true, "LIC" + npi.substring(6), state, LocalDate.now().plusYears(1)),
                new NetworkInfo(true, "PPO", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)),
                List.of(),
                "Standard verification - provider appears valid",
                7
            );
        };

        return JsonSupport.encodeToString(result);
    }

    /**
     * Result of provider verification check
     */
    public record ProviderVerificationResult(
        @JsonProperty("is_verified") boolean isVerified,
        @JsonProperty("npi") String npi,
        @JsonProperty("provider_name") String providerName,
        @JsonProperty("credentials") String credentials,
        @JsonProperty("license_info") LicenseInfo licenseInfo,
        @JsonProperty("network_info") NetworkInfo networkInfo,
        @JsonProperty("issues") List<String> issues,
        @JsonProperty("notes") String notes,
        @JsonProperty("trust_score") Integer trustScore
    ) {}

    /**
     * Provider license information
     */
    public record LicenseInfo(
        @JsonProperty("is_active") boolean isActive,
        @JsonProperty("license_number") String licenseNumber,
        @JsonProperty("state") String state,
        @JsonProperty("expiration_date") LocalDate expirationDate
    ) {}

    /**
     * Network participation information
     */
    public record NetworkInfo(
        @JsonProperty("in_network") boolean inNetwork,
        @JsonProperty("contract_type") String contractType,
        @JsonProperty("effective_date") LocalDate effectiveDate,
        @JsonProperty("termination_date") LocalDate terminationDate
    ) {}
}