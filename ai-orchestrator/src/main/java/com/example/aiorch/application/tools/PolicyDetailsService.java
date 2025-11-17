package com.example.aiorch.application.tools;

import akka.javasdk.JsonSupport;
import akka.javasdk.annotations.Description;
import akka.javasdk.annotations.FunctionTool;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * External service for retrieving member policy details and benefit information
 */
public class PolicyDetailsService {
    public static AtomicBoolean called = new AtomicBoolean(false);
    @FunctionTool(description = "Retrieve member policy details including benefit levels, deductibles, and coverage information")
    public String getPolicyDetails(
        @Description("The policy number to look up") String policyNumber,
        @Description("The member ID for specific member details") String memberId
    ) {
        called.set(true);
        // Mock implementation returning realistic policy data
        PolicyDetailsResult result = switch (policyNumber) {
            case "POL-123456" -> new PolicyDetailsResult(
                policyNumber,
                memberId,
                "Premium PPO Plan",
                "ACTIVE",
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 12, 31),
                new BenefitDetails(
                    BigDecimal.valueOf(1500.00),
                    BigDecimal.valueOf(380.00),
                    BigDecimal.valueOf(1120.00),
                    BigDecimal.valueOf(50.00),
                    BigDecimal.valueOf(50.00),
                    BigDecimal.ZERO
                ),
                new CoverageDetails(
                    100, 80, 50, 80,
                    List.of("D0000-D0999", "D1000-D1999", "D2000-D2999", "D6000-D6999"),
                    List.of("D9000-D9999")
                ),
                new CoordinationDetails(
                    false,
                    null,
                    "PRIMARY"
                ),
                "Active policy with standard PPO benefits"
            );

            case "POL-789123" -> new PolicyDetailsResult(
                policyNumber,
                memberId,
                "Basic HMO Plan",
                "ACTIVE",
                LocalDate.of(2024, 3, 1),
                LocalDate.of(2025, 2, 28),
                new BenefitDetails(
                    BigDecimal.valueOf(3000.00),
                    BigDecimal.valueOf(150.00),
                    BigDecimal.valueOf(2850.00),
                    BigDecimal.valueOf(25.00),
                    BigDecimal.valueOf(25.00),
                    BigDecimal.ZERO
                ),
                new CoverageDetails(
                    100, 70, 40, 70,
                    List.of("D0000-D0999", "D1000-D1999", "D2000-D2999", "D4000-D4999"),
                    List.of("D6000-D6999", "D8000-D8999")
                ),
                new CoordinationDetails(
                    false,
                    null,
                    "PRIMARY"
                ),
                "Basic HMO plan - primary coverage only"
            );

            case "POL-999999" -> new PolicyDetailsResult(
                policyNumber,
                memberId,
                "Expired Plan",
                "TERMINATED",
                LocalDate.of(2023, 1, 1),
                LocalDate.of(2023, 12, 31),
                new BenefitDetails(
                    BigDecimal.valueOf(1200.00),
                    BigDecimal.valueOf(1200.00),
                    BigDecimal.ZERO,
                    BigDecimal.valueOf(75.00),
                    BigDecimal.valueOf(75.00),
                    BigDecimal.ZERO
                ),
                new CoverageDetails(
                    0, 0, 0, 0,
                    List.of(),
                    List.of()
                ),
                new CoordinationDetails(
                    false,
                    null,
                    "PRIMARY"
                ),
                "Policy terminated - no active benefits"
            );

            case "POL-000000" -> new PolicyDetailsResult(
                policyNumber,
                memberId,
                "Pending Plan",
                "PENDING",
                LocalDate.of(2024, 12, 1),
                LocalDate.of(2025, 11, 30),
                new BenefitDetails(
                    BigDecimal.valueOf(1500.00),
                    BigDecimal.ZERO,
                    BigDecimal.valueOf(1500.00),
                    BigDecimal.valueOf(50.00),
                    BigDecimal.ZERO,
                    BigDecimal.valueOf(50.00)
                ),
                new CoverageDetails(
                    100, 80, 50, 80,
                    List.of("D0000-D0999", "D1000-D1999", "D2000-D2999", "D6000-D6999"),
                    List.of("D9000-D9999")
                ),
                new CoordinationDetails(
                    false,
                    null,
                    "PRIMARY"
                ),
                "Policy not yet active - waiting period applies"
            );

            default -> new PolicyDetailsResult(
                policyNumber,
                memberId,
                "Standard Plan",
                "ACTIVE",
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 12, 31),
                new BenefitDetails(
                    BigDecimal.valueOf(1500.00),
                    BigDecimal.valueOf(200.00),
                    BigDecimal.valueOf(1300.00),
                    BigDecimal.valueOf(50.00),
                    BigDecimal.valueOf(30.00),
                    BigDecimal.valueOf(20.00)
                ),
                new CoverageDetails(
                    100, 80, 50, 80,
                    List.of("D0000-D0999", "D1000-D1999", "D2000-D2999", "D6000-D6999"),
                    List.of()
                ),
                new CoordinationDetails(
                    false,
                    null,
                    "PRIMARY"
                ),
                "Standard policy with typical benefits"
            );
        };

        return JsonSupport.encodeToString(result);
    }

    /**
     * Result of policy details lookup
     */
    public record PolicyDetailsResult(
        @JsonProperty("policy_number") String policyNumber,
        @JsonProperty("member_id") String memberId,
        @JsonProperty("plan_name") String planName,
        @JsonProperty("status") String status,
        @JsonProperty("effective_date") LocalDate effectiveDate,
        @JsonProperty("termination_date") LocalDate terminationDate,
        @JsonProperty("benefit_details") BenefitDetails benefitDetails,
        @JsonProperty("coverage_details") CoverageDetails coverageDetails,
        @JsonProperty("coordination_details") CoordinationDetails coordinationDetails,
        @JsonProperty("notes") String notes
    ) {}

    /**
     * Member benefit amounts and limits
     */
    public record BenefitDetails(
        @JsonProperty("annual_maximum") BigDecimal annualMaximum,
        @JsonProperty("annual_used") BigDecimal annualUsed,
        @JsonProperty("annual_remaining") BigDecimal annualRemaining,
        @JsonProperty("deductible_amount") BigDecimal deductibleAmount,
        @JsonProperty("deductible_met") BigDecimal deductibleMet,
        @JsonProperty("deductible_remaining") BigDecimal deductibleRemaining
    ) {}

    /**
     * Coverage percentages and limitations
     */
    public record CoverageDetails(
        @JsonProperty("preventive_coverage_pct") Integer preventiveCoveragePct,
        @JsonProperty("basic_coverage_pct") Integer basicCoveragePct,
        @JsonProperty("major_coverage_pct") Integer majorCoveragePct,
        @JsonProperty("emergency_coverage_pct") Integer emergencyCoveragePct,
        @JsonProperty("covered_procedures") List<String> coveredProcedures,
        @JsonProperty("excluded_procedures") List<String> excludedProcedures
    ) {}

    /**
     * Coordination of benefits information
     */
    public record CoordinationDetails(
        @JsonProperty("has_other_insurance") boolean hasOtherInsurance,
        @JsonProperty("other_insurance_name") String otherInsuranceName,
        @JsonProperty("coordination_type") String coordinationType
    ) {}
}