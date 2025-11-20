package com.example.channelbpm.api;

import akka.javasdk.JsonSupport;
import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.Description;
import akka.javasdk.annotations.mcp.McpEndpoint;
import akka.javasdk.annotations.mcp.McpTool;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Comprehensive MCP endpoint providing all dental insurance services
 * Including provider verification, policy details, claims history, benefit calculation,
 * payment history, and coordination of benefits
 */
@McpEndpoint(serverName = "dental-services", serverVersion = "1.0.0")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.ALL))
public class DentalServicesMcpEndpoint {

    // Tracking flags for each service
    public static AtomicBoolean providerVerificationCalled = new AtomicBoolean(false);
    public static AtomicBoolean policyDetailsCalled = new AtomicBoolean(false);
    public static AtomicBoolean claimsHistoryCalled = new AtomicBoolean(false);
    public static AtomicBoolean benefitCalculationCalled = new AtomicBoolean(false);
    public static AtomicBoolean paymentHistoryCalled = new AtomicBoolean(false);
    public static AtomicBoolean coordinationOfBenefitsCalled = new AtomicBoolean(false);

    @McpTool(name = "verifyProvider", description = "Verify provider credentials including NPI validation, license status, and network participation")
    public String verifyProvider(
        @Description("The provider's NPI number to verify") String npi,
        @Description("The state where provider is licensed") String state
    ) {
        providerVerificationCalled.set(true);

        ProviderVerificationResult result = switch (npi) {
            case "1234567890" -> new ProviderVerificationResult(
                true, npi, "Dr. Robert Chen", "DDS",
                new LicenseInfo(true, "LIC123456", "Illinois", LocalDate.of(2025, 12, 31)),
                new NetworkInfo(true, "PPO", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)),
                List.of(), "Active provider in good standing", 5
            );
            case "9876543210" -> new ProviderVerificationResult(
                true, npi, "Dr. Maria Rodriguez", "DDS, MS",
                new LicenseInfo(true, "LIC789123", "Illinois", LocalDate.of(2025, 8, 15)),
                new NetworkInfo(true, "HMO", LocalDate.of(2024, 2, 1), LocalDate.of(2024, 12, 31)),
                List.of(), "Specialist provider with excellent standing", 9
            );
            default -> new ProviderVerificationResult(
                true, npi, "Dr. Generic Provider", "DDS",
                new LicenseInfo(true, "LIC" + npi.substring(6), state, LocalDate.now().plusYears(1)),
                new NetworkInfo(true, "PPO", LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)),
                List.of(), "Standard verification - provider appears valid", 7
            );
        };
        return JsonSupport.encodeToString(result);
    }

    @McpTool(name = "getPolicyDetails", description = "Retrieve member policy details including benefit levels, deductibles, and coverage information")
    public String getPolicyDetails(
        @Description("The policy number to look up") String policyNumber,
        @Description("The member ID for specific member details") String memberId
    ) {
        policyDetailsCalled.set(true);

        PolicyDetailsResult result = switch (policyNumber) {
            case "POL-123456" -> new PolicyDetailsResult(
                policyNumber, memberId, "Premium PPO Plan", "ACTIVE",
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31),
                new BenefitDetails(BigDecimal.valueOf(1500.00), BigDecimal.valueOf(380.00), BigDecimal.valueOf(1120.00),
                    BigDecimal.valueOf(50.00), BigDecimal.valueOf(50.00), BigDecimal.ZERO),
                new CoverageDetails(100, 80, 50, 80,
                    List.of("D0000-D0999", "D1000-D1999", "D2000-D2999", "D6000-D6999"),
                    List.of("D9000-D9999")),
                new CoordinationDetails(false, null, "PRIMARY"),
                "Active policy with standard PPO benefits"
            );
            case "POL-789123" -> new PolicyDetailsResult(
                policyNumber, memberId, "Basic HMO Plan", "ACTIVE",
                LocalDate.of(2024, 3, 1), LocalDate.of(2025, 2, 28),
                new BenefitDetails(BigDecimal.valueOf(3000.00), BigDecimal.valueOf(150.00), BigDecimal.valueOf(2850.00),
                    BigDecimal.valueOf(25.00), BigDecimal.valueOf(25.00), BigDecimal.ZERO),
                new CoverageDetails(100, 70, 40, 70,
                    List.of("D0000-D0999", "D1000-D1999", "D2000-D2999", "D4000-D4999"),
                    List.of("D6000-D6999", "D8000-D8999")),
                new CoordinationDetails(false, null, "PRIMARY"),
                "Basic HMO plan - primary coverage only"
            );
            default -> new PolicyDetailsResult(
                policyNumber, memberId, "Standard Plan", "ACTIVE",
                LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31),
                new BenefitDetails(BigDecimal.valueOf(1500.00), BigDecimal.valueOf(200.00), BigDecimal.valueOf(1300.00),
                    BigDecimal.valueOf(50.00), BigDecimal.valueOf(30.00), BigDecimal.valueOf(20.00)),
                new CoverageDetails(100, 80, 50, 80,
                    List.of("D0000-D0999", "D1000-D1999", "D2000-D2999", "D6000-D6999"), List.of()),
                new CoordinationDetails(false, null, "PRIMARY"),
                "Standard policy with typical benefits"
            );
        };
        return JsonSupport.encodeToString(result);
    }

    @McpTool(name = "getClaimsHistory", description = "Retrieve patient claims history for fraud detection and pattern analysis")
    public String getClaimsHistory(
        @Description("The patient ID to look up claims history for") String patientId,
        @Description("Number of years to look back (default 2)") Integer yearsBack
    ) {
        claimsHistoryCalled.set(true);
        int years = yearsBack != null ? yearsBack : 2;

        ClaimsHistoryResult result = switch (patientId) {
            case "DEN123456789" -> new ClaimsHistoryResult(
                patientId, "Sarah Michelle Johnson", years,
                List.of(
                    new HistoricalClaim("CLM-2024-003", LocalDate.of(2024, 4, 20), "D1110", "Cleaning", BigDecimal.valueOf(115.00), "PAID"),
                    new HistoricalClaim("CLM-2023-078", LocalDate.of(2023, 10, 15), "D1110", "Cleaning", BigDecimal.valueOf(110.00), "PAID")
                ),
                new PatternAnalysis(false, List.of(), 2, BigDecimal.valueOf(225.00), "Normal preventive care utilization pattern")
            );
            case "DEN987654321" -> new ClaimsHistoryResult(
                patientId, "Robert James Wilson", years,
                List.of(
                    new HistoricalClaim("CLM-2024-004", LocalDate.of(2024, 6, 10), "D1110", "Cleaning", BigDecimal.valueOf(125.00), "PAID"),
                    new HistoricalClaim("CLM-2023-115", LocalDate.of(2023, 12, 5), "D4355", "Scaling and root planing", BigDecimal.valueOf(650.00), "PAID"),
                    new HistoricalClaim("CLM-2023-089", LocalDate.of(2023, 6, 18), "D1110", "Cleaning", BigDecimal.valueOf(120.00), "PAID")
                ),
                new PatternAnalysis(false, List.of("Previous periodontal treatment - monitoring required"), 3, BigDecimal.valueOf(895.00),
                    "Patient has history of periodontal treatment, current claim appears consistent with ongoing care")
            );
            default -> new ClaimsHistoryResult(
                patientId, "Unknown Patient", years,
                List.of(new HistoricalClaim("CLM-2024-GEN", LocalDate.now().minusMonths(6), "D1110", "Cleaning", BigDecimal.valueOf(110.00), "PAID")),
                new PatternAnalysis(false, List.of(), 1, BigDecimal.valueOf(110.00), "Limited claims history available")
            );
        };
        return JsonSupport.encodeToString(result);
    }

    @McpTool(name = "calculateBenefitStatus", description = "Calculate current benefit status including deductibles, annual maximums, and remaining benefits")
    public String calculateBenefitStatus(
        @Description("The policy number to calculate benefits for") String policyNumber,
        @Description("The member ID for specific member benefits") String memberId,
        @Description("Current year for benefit calculation (YYYY format)") String benefitYear
    ) {
        benefitCalculationCalled.set(true);

        BenefitCalculationResult result = switch (policyNumber) {
            case "POL-123456" -> new BenefitCalculationResult(
                policyNumber, memberId, benefitYear,
                new AnnualBenefits(BigDecimal.valueOf(1500.00), BigDecimal.valueOf(380.00), BigDecimal.valueOf(1120.00),
                    LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)),
                new DeductibleStatus(BigDecimal.valueOf(50.00), BigDecimal.valueOf(50.00), BigDecimal.ZERO),
                "Active benefits with good remaining coverage"
            );
            default -> new BenefitCalculationResult(
                policyNumber, memberId, benefitYear,
                new AnnualBenefits(BigDecimal.valueOf(1200.00), BigDecimal.valueOf(200.00), BigDecimal.valueOf(1000.00),
                    LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)),
                new DeductibleStatus(BigDecimal.valueOf(100.00), BigDecimal.valueOf(75.00), BigDecimal.valueOf(25.00)),
                "Standard benefits calculation"
            );
        };
        return JsonSupport.encodeToString(result);
    }

    @McpTool(name = "getPaymentHistory", description = "Retrieve payment history for member and fee schedule allowable amounts")
    public String getPaymentHistory(
        @Description("The member ID to look up payment history for") String memberId,
        @Description("The procedure codes to check fee schedule for (comma-separated)") String procedureCodes,
        @Description("Number of months to look back for payment history (default 12)") Integer monthsBack
    ) {
        paymentHistoryCalled.set(true);
        int months = monthsBack != null ? monthsBack : 12;

        PaymentHistoryResult result = new PaymentHistoryResult(
            memberId, "Standard Member", months,
            List.of(
                new PaymentRecord("CLM-2024-001", LocalDate.of(2024, 8, 15), "D1110", "Cleaning",
                    BigDecimal.valueOf(120.00), BigDecimal.valueOf(120.00), BigDecimal.valueOf(120.00), "PAID")
            ),
            new PaymentSummary(BigDecimal.valueOf(120.00), BigDecimal.valueOf(120.00), BigDecimal.valueOf(120.00)),
            List.of(new FeeScheduleAmount("D1110", "Cleaning", BigDecimal.valueOf(120.00), BigDecimal.valueOf(120.00))),
            "Standard payment history - no issues detected"
        );
        return JsonSupport.encodeToString(result);
    }

    @McpTool(name = "checkCoordinationOfBenefits", description = "Check coordination of benefits rules and calculate primary/secondary coverage")
    public String checkCoordinationOfBenefits(
        @Description("Primary policy number") String primaryPolicy,
        @Description("Secondary policy number (if applicable)") String secondaryPolicy,
        @Description("Member ID") String memberId
    ) {
        coordinationOfBenefitsCalled.set(true);

        CoordinationOfBenefitsResult result = new CoordinationOfBenefitsResult(
            primaryPolicy, secondaryPolicy, memberId,
            new CobRule("STANDARD", "Primary pays first, secondary pays remainder up to 100% total coverage"),
            new CobCalculation(BigDecimal.valueOf(80.00), BigDecimal.valueOf(20.00), BigDecimal.valueOf(100.00)),
            "Standard COB rules apply - no special circumstances"
        );
        return JsonSupport.encodeToString(result);
    }

    // Record definitions
    public record ProviderVerificationResult(
        @JsonProperty("is_verified") boolean isVerified, @JsonProperty("npi") String npi,
        @JsonProperty("provider_name") String providerName, @JsonProperty("credentials") String credentials,
        @JsonProperty("license_info") LicenseInfo licenseInfo, @JsonProperty("network_info") NetworkInfo networkInfo,
        @JsonProperty("issues") List<String> issues, @JsonProperty("notes") String notes, @JsonProperty("trust_score") Integer trustScore
    ) {}

    public record LicenseInfo(@JsonProperty("is_active") boolean isActive, @JsonProperty("license_number") String licenseNumber,
        @JsonProperty("state") String state, @JsonProperty("expiration_date") LocalDate expirationDate) {}

    public record NetworkInfo(@JsonProperty("in_network") boolean inNetwork, @JsonProperty("contract_type") String contractType,
        @JsonProperty("effective_date") LocalDate effectiveDate, @JsonProperty("termination_date") LocalDate terminationDate) {}

    public record PolicyDetailsResult(@JsonProperty("policy_number") String policyNumber, @JsonProperty("member_id") String memberId,
        @JsonProperty("plan_name") String planName, @JsonProperty("status") String status,
        @JsonProperty("effective_date") LocalDate effectiveDate, @JsonProperty("termination_date") LocalDate terminationDate,
        @JsonProperty("benefit_details") BenefitDetails benefitDetails, @JsonProperty("coverage_details") CoverageDetails coverageDetails,
        @JsonProperty("coordination_details") CoordinationDetails coordinationDetails, @JsonProperty("notes") String notes) {}

    public record BenefitDetails(@JsonProperty("annual_maximum") BigDecimal annualMaximum, @JsonProperty("annual_used") BigDecimal annualUsed,
        @JsonProperty("annual_remaining") BigDecimal annualRemaining, @JsonProperty("deductible_amount") BigDecimal deductibleAmount,
        @JsonProperty("deductible_met") BigDecimal deductibleMet, @JsonProperty("deductible_remaining") BigDecimal deductibleRemaining) {}

    public record CoverageDetails(@JsonProperty("preventive_coverage_pct") Integer preventiveCoveragePct,
        @JsonProperty("basic_coverage_pct") Integer basicCoveragePct, @JsonProperty("major_coverage_pct") Integer majorCoveragePct,
        @JsonProperty("emergency_coverage_pct") Integer emergencyCoveragePct, @JsonProperty("covered_procedures") List<String> coveredProcedures,
        @JsonProperty("excluded_procedures") List<String> excludedProcedures) {}

    public record CoordinationDetails(@JsonProperty("has_other_insurance") boolean hasOtherInsurance,
        @JsonProperty("other_insurance_name") String otherInsuranceName, @JsonProperty("coordination_type") String coordinationType) {}

    public record ClaimsHistoryResult(@JsonProperty("patient_id") String patientId, @JsonProperty("patient_name") String patientName,
        @JsonProperty("years_searched") Integer yearsSearched, @JsonProperty("historical_claims") List<HistoricalClaim> historicalClaims,
        @JsonProperty("pattern_analysis") PatternAnalysis patternAnalysis) {}

    public record HistoricalClaim(@JsonProperty("claim_number") String claimNumber, @JsonProperty("service_date") LocalDate serviceDate,
        @JsonProperty("procedure_code") String procedureCode, @JsonProperty("procedure_description") String procedureDescription,
        @JsonProperty("amount") BigDecimal amount, @JsonProperty("status") String status) {}

    public record PatternAnalysis(@JsonProperty("fraud_indicators_found") boolean fraudIndicatorsFound,
        @JsonProperty("warning_flags") List<String> warningFlags, @JsonProperty("total_claims") Integer totalClaims,
        @JsonProperty("total_amount") BigDecimal totalAmount, @JsonProperty("analysis_notes") String analysisNotes) {}

    public record BenefitCalculationResult(@JsonProperty("policy_number") String policyNumber, @JsonProperty("member_id") String memberId,
        @JsonProperty("benefit_year") String benefitYear, @JsonProperty("annual_benefits") AnnualBenefits annualBenefits,
        @JsonProperty("deductible_status") DeductibleStatus deductibleStatus, @JsonProperty("notes") String notes) {}

    public record AnnualBenefits(@JsonProperty("maximum") BigDecimal maximum, @JsonProperty("used") BigDecimal used,
        @JsonProperty("remaining") BigDecimal remaining, @JsonProperty("period_start") LocalDate periodStart,
        @JsonProperty("period_end") LocalDate periodEnd) {}

    public record DeductibleStatus(@JsonProperty("amount") BigDecimal amount, @JsonProperty("met") BigDecimal met,
        @JsonProperty("remaining") BigDecimal remaining) {}

    public record PaymentHistoryResult(@JsonProperty("member_id") String memberId, @JsonProperty("member_name") String memberName,
        @JsonProperty("months_searched") Integer monthsSearched, @JsonProperty("payment_records") List<PaymentRecord> paymentRecords,
        @JsonProperty("payment_summary") PaymentSummary paymentSummary, @JsonProperty("fee_schedule") List<FeeScheduleAmount> feeSchedule,
        @JsonProperty("notes") String notes) {}

    public record PaymentRecord(@JsonProperty("claim_number") String claimNumber, @JsonProperty("service_date") LocalDate serviceDate,
        @JsonProperty("procedure_code") String procedureCode, @JsonProperty("procedure_description") String procedureDescription,
        @JsonProperty("billed_amount") BigDecimal billedAmount, @JsonProperty("allowed_amount") BigDecimal allowedAmount,
        @JsonProperty("paid_amount") BigDecimal paidAmount, @JsonProperty("status") String status) {}

    public record PaymentSummary(@JsonProperty("total_billed") BigDecimal totalBilled, @JsonProperty("total_allowed") BigDecimal totalAllowed,
        @JsonProperty("total_paid") BigDecimal totalPaid) {}

    public record FeeScheduleAmount(@JsonProperty("procedure_code") String procedureCode, @JsonProperty("description") String description,
        @JsonProperty("allowable_amount") BigDecimal allowableAmount, @JsonProperty("effective_amount") BigDecimal effectiveAmount) {}

    public record CoordinationOfBenefitsResult(@JsonProperty("primary_policy") String primaryPolicy,
        @JsonProperty("secondary_policy") String secondaryPolicy, @JsonProperty("member_id") String memberId,
        @JsonProperty("cob_rule") CobRule cobRule, @JsonProperty("calculation") CobCalculation calculation,
        @JsonProperty("notes") String notes) {}

    public record CobRule(@JsonProperty("rule_type") String ruleType, @JsonProperty("description") String description) {}

    public record CobCalculation(@JsonProperty("primary_coverage_pct") BigDecimal primaryCoveragePct,
        @JsonProperty("secondary_coverage_pct") BigDecimal secondaryCoveragePct, @JsonProperty("total_coverage_pct") BigDecimal totalCoveragePct) {}
}