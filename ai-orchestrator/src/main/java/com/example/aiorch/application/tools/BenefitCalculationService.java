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
 * External service for calculating member benefit levels, deductibles, and annual maximums
 */
public class BenefitCalculationService {

    public static AtomicBoolean called = new AtomicBoolean(false);

    @FunctionTool(description = "Calculate current benefit status including deductibles, annual maximums, and remaining benefits")
    public String calculateBenefitStatus(
        @Description("The policy number to calculate benefits for") String policyNumber,
        @Description("The member ID for specific member benefits") String memberId,
        @Description("Current year for benefit calculation (YYYY format)") String benefitYear
    ) {
        called.set(true);

        // Mock implementation returning realistic benefit calculation data
        BenefitCalculationResult result = switch (policyNumber) {
            case "POL-123456" -> new BenefitCalculationResult(
                policyNumber,
                memberId,
                benefitYear,
                new AnnualBenefits(
                    BigDecimal.valueOf(1500.00),
                    BigDecimal.valueOf(380.00),
                    BigDecimal.valueOf(1120.00),
                    LocalDate.of(2024, 1, 1),
                    LocalDate.of(2024, 12, 31)
                ),
                new DeductibleStatus(
                    BigDecimal.valueOf(50.00),
                    BigDecimal.valueOf(50.00),
                    BigDecimal.ZERO,
                    true
                ),
                new CoveragePercentages(
                    100, 80, 50, 80
                ),
                new FrequencyLimits(
                    List.of(
                        new FrequencyLimit("D1110", "Cleaning", 2, "per year", 1, LocalDate.of(2024, 5, 15)),
                        new FrequencyLimit("D0150", "X-rays", 1, "per year", 0, null)
                    )
                ),
                "Active policy with standard PPO benefits - deductible met"
            );

            case "POL-789123" -> new BenefitCalculationResult(
                policyNumber,
                memberId,
                benefitYear,
                new AnnualBenefits(
                    BigDecimal.valueOf(1000.00),
                    BigDecimal.valueOf(750.00),
                    BigDecimal.valueOf(250.00),
                    LocalDate.of(2024, 3, 1),
                    LocalDate.of(2025, 2, 28)
                ),
                new DeductibleStatus(
                    BigDecimal.valueOf(25.00),
                    BigDecimal.valueOf(15.00),
                    BigDecimal.valueOf(10.00),
                    false
                ),
                new CoveragePercentages(
                    100, 70, 40, 70
                ),
                new FrequencyLimits(
                    List.of(
                        new FrequencyLimit("D1110", "Cleaning", 2, "per year", 2, LocalDate.of(2024, 10, 1)),
                        new FrequencyLimit("D0150", "X-rays", 1, "per year", 1, LocalDate.of(2024, 8, 15))
                    )
                ),
                "HMO plan nearing annual maximum - frequency limits reached for some procedures"
            );

            case "POL-999999" -> new BenefitCalculationResult(
                policyNumber,
                memberId,
                benefitYear,
                new AnnualBenefits(
                    BigDecimal.valueOf(1200.00),
                    BigDecimal.valueOf(1200.00),
                    BigDecimal.ZERO,
                    LocalDate.of(2023, 1, 1),
                    LocalDate.of(2023, 12, 31)
                ),
                new DeductibleStatus(
                    BigDecimal.valueOf(75.00),
                    BigDecimal.valueOf(75.00),
                    BigDecimal.ZERO,
                    true
                ),
                new CoveragePercentages(
                    0, 0, 0, 0
                ),
                new FrequencyLimits(List.of()),
                "Policy terminated - no remaining benefits available"
            );

            default -> new BenefitCalculationResult(
                policyNumber,
                memberId,
                benefitYear,
                new AnnualBenefits(
                    BigDecimal.valueOf(1500.00),
                    BigDecimal.valueOf(200.00),
                    BigDecimal.valueOf(1300.00),
                    LocalDate.of(2024, 1, 1),
                    LocalDate.of(2024, 12, 31)
                ),
                new DeductibleStatus(
                    BigDecimal.valueOf(50.00),
                    BigDecimal.valueOf(30.00),
                    BigDecimal.valueOf(20.00),
                    false
                ),
                new CoveragePercentages(
                    100, 80, 50, 80
                ),
                new FrequencyLimits(
                    List.of(
                        new FrequencyLimit("D1110", "Cleaning", 2, "per year", 0, null)
                    )
                ),
                "Standard policy with typical benefit utilization"
            );
        };

        return JsonSupport.encodeToString(result);
    }

    /**
     * Result of benefit calculation lookup
     */
    public record BenefitCalculationResult(
        @JsonProperty("policy_number") String policyNumber,
        @JsonProperty("member_id") String memberId,
        @JsonProperty("benefit_year") String benefitYear,
        @JsonProperty("annual_benefits") AnnualBenefits annualBenefits,
        @JsonProperty("deductible_status") DeductibleStatus deductibleStatus,
        @JsonProperty("coverage_percentages") CoveragePercentages coveragePercentages,
        @JsonProperty("frequency_limits") FrequencyLimits frequencyLimits,
        @JsonProperty("notes") String notes
    ) {}

    /**
     * Annual benefit amounts and utilization
     */
    public record AnnualBenefits(
        @JsonProperty("annual_maximum") BigDecimal annualMaximum,
        @JsonProperty("amount_used_to_date") BigDecimal amountUsedToDate,
        @JsonProperty("remaining_benefits") BigDecimal remainingBenefits,
        @JsonProperty("benefit_year_start") LocalDate benefitYearStart,
        @JsonProperty("benefit_year_end") LocalDate benefitYearEnd
    ) {}

    /**
     * Member deductible status
     */
    public record DeductibleStatus(
        @JsonProperty("annual_deductible") BigDecimal annualDeductible,
        @JsonProperty("deductible_met") BigDecimal deductibleMet,
        @JsonProperty("deductible_remaining") BigDecimal deductibleRemaining,
        @JsonProperty("is_deductible_satisfied") boolean isDeductibleSatisfied
    ) {}

    /**
     * Coverage percentages by procedure type
     */
    public record CoveragePercentages(
        @JsonProperty("preventive_pct") Integer preventivePct,
        @JsonProperty("basic_pct") Integer basicPct,
        @JsonProperty("major_pct") Integer majorPct,
        @JsonProperty("emergency_pct") Integer emergencyPct
    ) {}

    /**
     * Frequency limitations tracking
     */
    public record FrequencyLimits(
        @JsonProperty("procedure_limits") List<FrequencyLimit> procedureLimits
    ) {}

    /**
     * Individual procedure frequency limit
     */
    public record FrequencyLimit(
        @JsonProperty("procedure_code") String procedureCode,
        @JsonProperty("procedure_name") String procedureName,
        @JsonProperty("allowed_frequency") Integer allowedFrequency,
        @JsonProperty("time_period") String timePeriod,
        @JsonProperty("times_used") Integer timesUsed,
        @JsonProperty("last_service_date") LocalDate lastServiceDate
    ) {}
}