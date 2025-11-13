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
 * External service for coordination of benefits (COB) checks and other insurance verification
 */
public class CoordinationOfBenefitsService {

    public static AtomicBoolean called = new AtomicBoolean(false);

    @FunctionTool(description = "Check for coordination of benefits with other insurance plans and calculate benefit coordination")
    public String checkCoordinationOfBenefits(
        @Description("The member ID to check for other insurance") String memberId,
        @Description("The current claim amount for COB calculation") String claimAmount,
        @Description("The procedure codes being claimed (comma-separated)") String procedureCodes
    ) {
        called.set(true);

        // Mock implementation returning realistic COB data
        CoordinationOfBenefitsResult result = switch (memberId) {
            case "MEM-12345" -> new CoordinationOfBenefitsResult(
                memberId,
                "John Doe",
                false,
                null,
                null,
                "PRIMARY",
                BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                BigDecimal.ZERO,
                BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                List.of(),
                "No other insurance - this plan pays as primary"
            );

            case "MEM-67890" -> new CoordinationOfBenefitsResult(
                memberId,
                "Jane Smith",
                true,
                new OtherInsuranceInfo(
                    "Medicare Part A",
                    "MEDICARE",
                    "12345678A",
                    LocalDate.of(2020, 1, 1),
                    null,
                    "ACTIVE"
                ),
                new PrimaryPayment(
                    "Medicare Part A",
                    BigDecimal.valueOf(400.00),
                    LocalDate.now().minusDays(5),
                    "CLAIM-MEDICARE-001",
                    List.of("D3330", "D2391")
                ),
                "SECONDARY",
                BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                BigDecimal.valueOf(400.00),
                BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")).subtract(BigDecimal.valueOf(400.00)).max(BigDecimal.ZERO),
                List.of(
                    new CobCalculation("D3330", BigDecimal.valueOf(800.00), BigDecimal.valueOf(400.00), BigDecimal.valueOf(400.00), "Standard COB - secondary payer"),
                    new CobCalculation("D2391", BigDecimal.valueOf(180.00), BigDecimal.ZERO, BigDecimal.valueOf(180.00), "Not covered by primary - full secondary benefit")
                ),
                "Medicare coordination - this plan pays secondary after Medicare"
            );

            case "MEM-99999" -> new CoordinationOfBenefitsResult(
                memberId,
                "Dual Coverage Member",
                true,
                new OtherInsuranceInfo(
                    "Employer Group Plan",
                    "GROUP",
                    "GRP-EMP-789",
                    LocalDate.of(2024, 1, 1),
                    LocalDate.of(2024, 12, 31),
                    "ACTIVE"
                ),
                new PrimaryPayment(
                    "Employer Group Plan",
                    BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                    LocalDate.now().minusDays(2),
                    "CLAIM-GRP-456",
                    List.of(procedureCodes != null ? procedureCodes.split(",")[0] : "D1110")
                ),
                "SECONDARY",
                BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                BigDecimal.ZERO,
                List.of(
                    new CobCalculation(
                        procedureCodes != null ? procedureCodes.split(",")[0] : "D1110",
                        BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                        BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                        BigDecimal.ZERO,
                        "Primary plan paid full amount - no secondary benefit payable"
                    )
                ),
                "Group plan coordination - no additional benefit payable"
            );

            case "MEM-00000" -> new CoordinationOfBenefitsResult(
                memberId,
                "Pending COB Member",
                true,
                new OtherInsuranceInfo(
                    "Other Insurance Plan",
                    "UNKNOWN",
                    "PENDING-VERIFICATION",
                    null,
                    null,
                    "PENDING"
                ),
                null,
                "UNKNOWN",
                BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                List.of(),
                "Other insurance information pending verification - manual COB review required"
            );

            default -> new CoordinationOfBenefitsResult(
                memberId,
                "Standard Member",
                false,
                null,
                null,
                "PRIMARY",
                BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                BigDecimal.ZERO,
                BigDecimal.valueOf(Double.parseDouble(claimAmount != null ? claimAmount : "0")),
                List.of(),
                "No COB information on file - this plan pays as primary"
            );
        };

        return JsonSupport.encodeToString(result);
    }

    /**
     * Result of coordination of benefits check
     */
    public record CoordinationOfBenefitsResult(
        @JsonProperty("member_id") String memberId,
        @JsonProperty("member_name") String memberName,
        @JsonProperty("has_other_insurance") boolean hasOtherInsurance,
        @JsonProperty("other_insurance_info") OtherInsuranceInfo otherInsuranceInfo,
        @JsonProperty("primary_payment") PrimaryPayment primaryPayment,
        @JsonProperty("coordination_type") String coordinationType,
        @JsonProperty("total_allowable_amount") BigDecimal totalAllowableAmount,
        @JsonProperty("primary_paid_amount") BigDecimal primaryPaidAmount,
        @JsonProperty("secondary_payable_amount") BigDecimal secondaryPayableAmount,
        @JsonProperty("cob_calculations") List<CobCalculation> cobCalculations,
        @JsonProperty("notes") String notes
    ) {}

    /**
     * Information about other insurance coverage
     */
    public record OtherInsuranceInfo(
        @JsonProperty("insurance_name") String insuranceName,
        @JsonProperty("insurance_type") String insuranceType,
        @JsonProperty("policy_number") String policyNumber,
        @JsonProperty("effective_date") LocalDate effectiveDate,
        @JsonProperty("termination_date") LocalDate terminationDate,
        @JsonProperty("status") String status
    ) {}

    /**
     * Primary insurance payment information
     */
    public record PrimaryPayment(
        @JsonProperty("primary_payer_name") String primaryPayerName,
        @JsonProperty("amount_paid") BigDecimal amountPaid,
        @JsonProperty("payment_date") LocalDate paymentDate,
        @JsonProperty("primary_claim_number") String primaryClaimNumber,
        @JsonProperty("procedures_covered") List<String> proceduresCovered
    ) {}

    /**
     * COB calculation for individual procedures
     */
    public record CobCalculation(
        @JsonProperty("procedure_code") String procedureCode,
        @JsonProperty("allowable_amount") BigDecimal allowableAmount,
        @JsonProperty("primary_payment") BigDecimal primaryPayment,
        @JsonProperty("secondary_benefit") BigDecimal secondaryBenefit,
        @JsonProperty("calculation_notes") String calculationNotes
    ) {}
}