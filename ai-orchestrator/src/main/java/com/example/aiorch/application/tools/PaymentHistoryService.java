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
 * External service for retrieving payment history and fee schedule information
 */
public class PaymentHistoryService {

    public static AtomicBoolean called = new AtomicBoolean(false);

    @FunctionTool(description = "Retrieve payment history for member and fee schedule allowable amounts")
    public String getPaymentHistory(
        @Description("The member ID to look up payment history for") String memberId,
        @Description("The procedure codes to check fee schedule for (comma-separated)") String procedureCodes,
        @Description("Number of months to look back for payment history (default 12)") Integer monthsBack
    ) {
        called.set(true);
        int months = monthsBack != null ? monthsBack : 12;

        // Mock implementation returning realistic payment history data
        PaymentHistoryResult result = switch (memberId) {
            case "MEM-12345" -> new PaymentHistoryResult(
                memberId,
                "John Doe",
                months,
                List.of(
                    new PaymentRecord("CLM-2024-001", LocalDate.of(2024, 8, 15), "D1110", "Cleaning", BigDecimal.valueOf(120.00), BigDecimal.valueOf(120.00), BigDecimal.valueOf(120.00), "PAID"),
                    new PaymentRecord("CLM-2024-020", LocalDate.of(2024, 2, 10), "D1110", "Cleaning", BigDecimal.valueOf(115.00), BigDecimal.valueOf(115.00), BigDecimal.valueOf(115.00), "PAID"),
                    new PaymentRecord("CLM-2024-035", LocalDate.of(2024, 6, 22), "D2391", "Filling", BigDecimal.valueOf(200.00), BigDecimal.valueOf(180.00), BigDecimal.valueOf(144.00), "PAID")
                ),
                new PaymentSummary(
                    BigDecimal.valueOf(379.00),
                    BigDecimal.valueOf(415.00),
                    BigDecimal.valueOf(379.00),
                    3
                ),
                getFeeSchedule(procedureCodes),
                "Standard payment history - no issues identified"
            );

            case "MEM-67890" -> new PaymentHistoryResult(
                memberId,
                "Jane Smith",
                months,
                List.of(
                    new PaymentRecord("CLM-2024-088", LocalDate.of(2024, 10, 1), "D6240", "Crown", BigDecimal.valueOf(1500.00), BigDecimal.valueOf(1200.00), BigDecimal.valueOf(600.00), "PAID"),
                    new PaymentRecord("CLM-2024-067", LocalDate.of(2024, 7, 12), "D3330", "Root Canal", BigDecimal.valueOf(900.00), BigDecimal.valueOf(800.00), BigDecimal.valueOf(640.00), "PAID"),
                    new PaymentRecord("CLM-2024-045", LocalDate.of(2024, 4, 8), "D1110", "Cleaning", BigDecimal.valueOf(125.00), BigDecimal.valueOf(125.00), BigDecimal.valueOf(125.00), "PAID")
                ),
                new PaymentSummary(
                    BigDecimal.valueOf(1365.00),
                    BigDecimal.valueOf(2525.00),
                    BigDecimal.valueOf(2125.00),
                    3
                ),
                getFeeSchedule(procedureCodes),
                "High utilization with major procedures - approaching annual maximum"
            );

            case "MEM-99999" -> new PaymentHistoryResult(
                memberId,
                "Frequent User",
                months,
                List.of(
                    new PaymentRecord("CLM-2024-111", LocalDate.of(2024, 11, 1), "D1110", "Cleaning", BigDecimal.valueOf(120.00), BigDecimal.valueOf(120.00), BigDecimal.ZERO, "DENIED_FREQUENCY"),
                    new PaymentRecord("CLM-2024-110", LocalDate.of(2024, 10, 28), "D1110", "Cleaning", BigDecimal.valueOf(125.00), BigDecimal.valueOf(125.00), BigDecimal.valueOf(125.00), "PAID"),
                    new PaymentRecord("CLM-2024-109", LocalDate.of(2024, 4, 15), "D1110", "Cleaning", BigDecimal.valueOf(115.00), BigDecimal.valueOf(115.00), BigDecimal.valueOf(115.00), "PAID")
                ),
                new PaymentSummary(
                    BigDecimal.valueOf(240.00),
                    BigDecimal.valueOf(360.00),
                    BigDecimal.valueOf(360.00),
                    3
                ),
                getFeeSchedule(procedureCodes),
                "WARNING: Recent frequency limit violation for procedure D1110"
            );

            default -> new PaymentHistoryResult(
                memberId,
                "Standard Member",
                months,
                List.of(
                    new PaymentRecord("CLM-2024-GEN", LocalDate.now().minusMonths(3), "D1110", "Cleaning", BigDecimal.valueOf(110.00), BigDecimal.valueOf(110.00), BigDecimal.valueOf(110.00), "PAID")
                ),
                new PaymentSummary(
                    BigDecimal.valueOf(110.00),
                    BigDecimal.valueOf(110.00),
                    BigDecimal.valueOf(110.00),
                    1
                ),
                getFeeSchedule(procedureCodes),
                "Limited payment history - new member"
            );
        };

        return JsonSupport.encodeToString(result);
    }

    private static List<FeeScheduleItem> getFeeSchedule(String procedureCodes) {
        if (procedureCodes == null || procedureCodes.isEmpty()) {
            return List.of();
        }

        return List.of(
            new FeeScheduleItem("D1110", "Cleaning", BigDecimal.valueOf(120.00)),
            new FeeScheduleItem("D0150", "X-rays", BigDecimal.valueOf(85.00)),
            new FeeScheduleItem("D2391", "Composite Filling", BigDecimal.valueOf(180.00)),
            new FeeScheduleItem("D3330", "Root Canal", BigDecimal.valueOf(800.00)),
            new FeeScheduleItem("D6240", "Crown", BigDecimal.valueOf(1200.00)),
            new FeeScheduleItem("D7140", "Extraction", BigDecimal.valueOf(150.00))
        );
    }

    /**
     * Result of payment history lookup
     */
    public record PaymentHistoryResult(
        @JsonProperty("member_id") String memberId,
        @JsonProperty("member_name") String memberName,
        @JsonProperty("months_searched") Integer monthsSearched,
        @JsonProperty("payment_records") List<PaymentRecord> paymentRecords,
        @JsonProperty("payment_summary") PaymentSummary paymentSummary,
        @JsonProperty("fee_schedule") List<FeeScheduleItem> feeSchedule,
        @JsonProperty("notes") String notes
    ) {}

    /**
     * Individual payment record
     */
    public record PaymentRecord(
        @JsonProperty("claim_number") String claimNumber,
        @JsonProperty("service_date") LocalDate serviceDate,
        @JsonProperty("procedure_code") String procedureCode,
        @JsonProperty("procedure_description") String procedureDescription,
        @JsonProperty("submitted_amount") BigDecimal submittedAmount,
        @JsonProperty("allowable_amount") BigDecimal allowableAmount,
        @JsonProperty("paid_amount") BigDecimal paidAmount,
        @JsonProperty("payment_status") String paymentStatus
    ) {}

    /**
     * Summary of payment totals
     */
    public record PaymentSummary(
        @JsonProperty("total_paid_amount") BigDecimal totalPaidAmount,
        @JsonProperty("total_submitted_amount") BigDecimal totalSubmittedAmount,
        @JsonProperty("total_allowable_amount") BigDecimal totalAllowableAmount,
        @JsonProperty("total_claims_count") Integer totalClaimsCount
    ) {}

    /**
     * Fee schedule allowable amounts
     */
    public record FeeScheduleItem(
        @JsonProperty("procedure_code") String procedureCode,
        @JsonProperty("procedure_description") String procedureDescription,
        @JsonProperty("allowable_amount") BigDecimal allowableAmount
    ) {}
}