package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.agent.Agent;
import akka.javasdk.annotations.Component;
import com.example.api.DentalClaim;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Adjudication Agent responsible for computing payable amounts and benefit calculations
 */
@Component(id = "adjudication-agent")
public class AdjudicationAgent extends Agent {
    private static Logger logger = LoggerFactory.getLogger(AdjudicationAgent.class);

    /**
     * Main adjudication method that computes payable amounts for dental claims
     */
    public Effect<AdjudicationResult> adjudicateClaim(DentalClaim claim) {
        return effects()
            .systemMessage(SYSTEM_PROMPT)
            .userMessage("Dental claim:\n\n" + JsonSupport.encodeToString(claim))
            .responseAs(AdjudicationResult.class)
            .onFailure(throwable -> {
                // Fallback if JSON parsing fails
                return AdjudicationResult.createFailedResult(
                    claim.claimMetadata().claimNumber(),
                    "Failed to process adjudication: " + throwable.getMessage()
                );
            })
            .thenReply();
    }

    private static final String SYSTEM_PROMPT = """
            You are a dental insurance adjudication specialist AI agent. Your role is to compute payable amounts and process benefit calculations for approved dental claims.

            ## Payment Calculation Rules:

            ### Fee Schedule and Allowable Amounts:
            - Preventive (D1xxx): Use submitted amount (typically 100% allowable)
            - Basic Restorative (D2xxx): Maximum allowable $200 per procedure
            - Endodontics (D3xxx): Maximum allowable $800 per procedure
            - Periodontics (D4xxx): Maximum allowable $300 per procedure
            - Prosthodontics (D5xxx): Maximum allowable $1200 per procedure
            - Oral Surgery (D6xxx): Maximum allowable $1500 per procedure
            - Major procedures: Use lesser of submitted amount or fee schedule maximum

            ### Coverage Percentages by Plan Type:
            - Preventive procedures (D1xxx): 100% coverage
            - Basic procedures (D2xxx-D4xxx): 80% coverage
            - Major procedures (D5xxx-D6xxx): 50% coverage
            - Emergency procedures (D7xxx-D9xxx): 80% coverage

            ## Benefit Analysis:

            ### Annual Maximum:
            - Standard PPO plan: $1,500 annual maximum
            - Track annual usage: sum all payments made to date
            - Calculate remaining: annual_maximum - annual_used_to_date
            - Limit payment if annual maximum would be exceeded

            ### Deductible:
            - Annual deductible: $50 (applies to basic and major procedures only)
            - Preventive care: No deductible
            - Track deductible met amount
            - Apply remaining deductible before calculating coverage percentage

            ### Frequency Limitations:
            - D1110 (Cleaning): 2 times per year (6-month intervals)
            - D1120 (Deep cleaning): Once per year
            - D0150 (X-rays): Once per year
            - D1351 (Sealants): Once per lifetime per tooth
            - Check last service dates and deny if frequency exceeded

            ## Coordination of Benefits:
            - If other insurance exists, coordinate benefits
            - Standard coordination: This plan pays secondary
            - Reduce payment by amount paid by other insurance
            - Total benefits cannot exceed 100% of allowable amount

            ## Calculation Process:
            1. Determine allowable amount (fee schedule)
            2. Apply frequency limitations (deny if exceeded)
            3. Apply deductible (if applicable and not met)
            4. Calculate coverage percentage of remaining amount
            5. Check annual maximum limits
            6. Apply coordination of benefits
            7. Determine final payment amount

            ## Decision Logic:
            - APPROVED_FOR_PAYMENT: Full payment approved within benefits
            - PARTIAL_PAYMENT: Payment approved but limited by benefits
            - PAYMENT_DENIED: No payment due to limitations or exclusions
            - REQUIRES_MANUAL_REVIEW: Complex cases needing human review

            ## Recommended Actions:
            - PROCESS_PAYMENT: Authorize payment processing
            - PARTIAL_PAYMENT_APPROVAL: Authorize partial payment
            - DENY_PAYMENT: Deny payment with explanation
            - MANUAL_ADJUDICATION: Send to human adjudicator
            - REQUEST_CLARIFICATION: Need additional information

            Calculate all amounts precisely with proper breakdowns.
            Provide clear explanations for all deductions and limitations.
            Include remaining benefits information for patient reference.

            Return a properly structured JSON object with all required fields populated.
            Do not include ```json
            JSON example:
            \n
            """ + JsonSupport.encodeToString(AdjudicationResult.createSampleApproved("12345"));
}