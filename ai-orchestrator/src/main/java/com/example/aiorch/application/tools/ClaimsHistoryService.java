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
 * External service for retrieving patient claims history and patterns
 */
public class ClaimsHistoryService {

    public static AtomicBoolean called = new AtomicBoolean(false);

    @FunctionTool(description = "Retrieve patient claims history for fraud detection and pattern analysis")
    public String getClaimsHistory(
        @Description("The patient ID to look up claims history for") String patientId,
        @Description("Number of years to look back (default 2)") Integer yearsBack
    ) {
        called.set(true);
        int years = yearsBack != null ? yearsBack : 2;

        // Mock implementation returning realistic claims history data
        ClaimsHistoryResult result = switch (patientId) {
            case "PAT-12345" -> new ClaimsHistoryResult(
                patientId,
                "John Doe",
                years,
                List.of(
                    new HistoricalClaim("CLM-2024-001", LocalDate.of(2024, 8, 15), "D1110", "Cleaning", BigDecimal.valueOf(120.00), "PAID"),
                    new HistoricalClaim("CLM-2024-002", LocalDate.of(2024, 2, 10), "D1110", "Cleaning", BigDecimal.valueOf(115.00), "PAID"),
                    new HistoricalClaim("CLM-2023-045", LocalDate.of(2023, 9, 22), "D2391", "Filling", BigDecimal.valueOf(180.00), "PAID"),
                    new HistoricalClaim("CLM-2023-078", LocalDate.of(2023, 3, 5), "D1110", "Cleaning", BigDecimal.valueOf(110.00), "PAID")
                ),
                new PatternAnalysis(
                    false,
                    List.of(),
                    2,
                    BigDecimal.valueOf(525.00),
                    "Normal utilization pattern for preventive and basic care"
                )
            );

            case "PAT-67890" -> new ClaimsHistoryResult(
                patientId,
                "Jane Smith",
                years,
                List.of(
                    new HistoricalClaim("CLM-2024-055", LocalDate.of(2024, 10, 1), "D6240", "Crown", BigDecimal.valueOf(1500.00), "PAID"),
                    new HistoricalClaim("CLM-2024-033", LocalDate.of(2024, 7, 12), "D3330", "Root Canal", BigDecimal.valueOf(900.00), "PAID"),
                    new HistoricalClaim("CLM-2024-012", LocalDate.of(2024, 4, 8), "D1110", "Cleaning", BigDecimal.valueOf(125.00), "PAID"),
                    new HistoricalClaim("CLM-2023-167", LocalDate.of(2023, 11, 18), "D1110", "Cleaning", BigDecimal.valueOf(120.00), "PAID"),
                    new HistoricalClaim("CLM-2023-089", LocalDate.of(2023, 5, 25), "D1110", "Cleaning", BigDecimal.valueOf(115.00), "PAID")
                ),
                new PatternAnalysis(
                    false,
                    List.of("High-cost procedures but appropriate sequencing"),
                    5,
                    BigDecimal.valueOf(2660.00),
                    "Heavy utilization due to complex treatment plan - appears legitimate"
                )
            );

            case "PAT-99999" -> new ClaimsHistoryResult(
                patientId,
                "Suspicious Patient",
                years,
                List.of(
                    new HistoricalClaim("CLM-2024-088", LocalDate.of(2024, 11, 1), "D1110", "Cleaning", BigDecimal.valueOf(120.00), "PAID"),
                    new HistoricalClaim("CLM-2024-087", LocalDate.of(2024, 10, 28), "D1110", "Cleaning", BigDecimal.valueOf(125.00), "PAID"),
                    new HistoricalClaim("CLM-2024-086", LocalDate.of(2024, 10, 15), "D1110", "Cleaning", BigDecimal.valueOf(130.00), "PAID"),
                    new HistoricalClaim("CLM-2024-085", LocalDate.of(2024, 9, 30), "D1110", "Cleaning", BigDecimal.valueOf(120.00), "PAID"),
                    new HistoricalClaim("CLM-2024-084", LocalDate.of(2024, 9, 15), "D1110", "Cleaning", BigDecimal.valueOf(115.00), "PAID")
                ),
                new PatternAnalysis(
                    true,
                    List.of("Excessive frequency - 5 cleanings in 2 months", "Same procedure code repeated", "Different providers for same service"),
                    5,
                    BigDecimal.valueOf(610.00),
                    "WARNING: Highly suspicious pattern - potential fraud"
                )
            );

            case "PAT-00000" -> new ClaimsHistoryResult(
                patientId,
                "New Patient",
                years,
                List.of(),
                new PatternAnalysis(
                    false,
                    List.of(),
                    0,
                    BigDecimal.ZERO,
                    "No previous claims history - new patient"
                )
            );

            case "DEN123456789" -> new ClaimsHistoryResult(
                patientId,
                "Sarah Michelle Johnson",
                years,
                List.of(
                    new HistoricalClaim("CLM-2024-003", LocalDate.of(2024, 4, 20), "D1110", "Cleaning", BigDecimal.valueOf(115.00), "PAID"),
                    new HistoricalClaim("CLM-2023-078", LocalDate.of(2023, 10, 15), "D1110", "Cleaning", BigDecimal.valueOf(110.00), "PAID")
                ),
                new PatternAnalysis(
                    false,
                    List.of(),
                    2,
                    BigDecimal.valueOf(225.00),
                    "Normal preventive care utilization pattern"
                )
            );

            case "DEN987654321" -> new ClaimsHistoryResult(
                patientId,
                "Robert James Wilson",
                years,
                List.of(
                    new HistoricalClaim("CLM-2024-004", LocalDate.of(2024, 6, 10), "D1110", "Cleaning", BigDecimal.valueOf(125.00), "PAID"),
                    new HistoricalClaim("CLM-2023-115", LocalDate.of(2023, 12, 5), "D4355", "Scaling and root planing", BigDecimal.valueOf(650.00), "PAID"),
                    new HistoricalClaim("CLM-2023-089", LocalDate.of(2023, 6, 18), "D1110", "Cleaning", BigDecimal.valueOf(120.00), "PAID")
                ),
                new PatternAnalysis(
                    false,
                    List.of("Previous periodontal treatment - monitoring required"),
                    3,
                    BigDecimal.valueOf(895.00),
                    "Patient has history of periodontal treatment, current claim appears consistent with ongoing care"
                )
            );

            default -> new ClaimsHistoryResult(
                patientId,
                "Unknown Patient",
                years,
                List.of(
                    new HistoricalClaim("CLM-2024-GEN", LocalDate.now().minusMonths(6), "D1110", "Cleaning", BigDecimal.valueOf(110.00), "PAID")
                ),
                new PatternAnalysis(
                    false,
                    List.of(),
                    1,
                    BigDecimal.valueOf(110.00),
                    "Limited claims history available"
                )
            );
        };

        return JsonSupport.encodeToString(result);
    }

    /**
     * Result of claims history lookup
     */
    public record ClaimsHistoryResult(
        @JsonProperty("patient_id") String patientId,
        @JsonProperty("patient_name") String patientName,
        @JsonProperty("years_searched") Integer yearsSearched,
        @JsonProperty("historical_claims") List<HistoricalClaim> historicalClaims,
        @JsonProperty("pattern_analysis") PatternAnalysis patternAnalysis
    ) {}

    /**
     * Individual historical claim record
     */
    public record HistoricalClaim(
        @JsonProperty("claim_number") String claimNumber,
        @JsonProperty("service_date") LocalDate serviceDate,
        @JsonProperty("procedure_code") String procedureCode,
        @JsonProperty("procedure_description") String procedureDescription,
        @JsonProperty("amount") BigDecimal amount,
        @JsonProperty("status") String status
    ) {}

    /**
     * Analysis of claims patterns for fraud detection
     */
    public record PatternAnalysis(
        @JsonProperty("fraud_indicators_found") boolean fraudIndicatorsFound,
        @JsonProperty("warning_flags") List<String> warningFlags,
        @JsonProperty("total_claims") Integer totalClaims,
        @JsonProperty("total_amount") BigDecimal totalAmount,
        @JsonProperty("analysis_notes") String analysisNotes
    ) {}
}