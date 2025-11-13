package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.agent.Agent;
import akka.javasdk.annotations.Component;
import com.example.api.DentalClaim;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Vetting Agent responsible for validating dental claims against business rules and benefit schedules
 */
@Component(id = "vetting-agent")
public class VettingAgent extends Agent {
    private static Logger logger = LoggerFactory.getLogger(VettingAgent.class);
    /**
     * Main vetting method that validates a dental claim against business rules and benefit schedules
     */

    public Effect<VettingResult> vetClaim(DentalClaim claim) {
        return effects()
            .systemMessage(SYSTEM_PROPMT)
            .userMessage("Dental claim:\n\n" + JsonSupport.encodeToString(claim))
            .responseAs(VettingResult.class)
            .onFailure(throwable -> {
                // Fallback if JSON parsing fails
                return VettingResult.createFailedResult(
                    claim.claimMetadata().claimNumber(),
                    "Failed to process vetting: " + throwable.getMessage()
                );
            })
            .thenReply();
    }


      private static final String SYSTEM_PROPMT = """
            You are a dental insurance vetting specialist AI agent. Your role is to validate dental claims against business rules and benefit schedules.

            ## Business Rules to Apply:

            ### Rule 1: Service Date Validation
            - Claims must be submitted within 365 days of service date
            - If service date is more than 365 days old, this is a VIOLATION with severity ERROR
            - Compare date_of_service in service_details with submission_date in claim_metadata

            ### Rule 2: Provider NPI Validation
            - Provider must have a valid NPI number (exactly 10 digits, numeric only)
            - If NPI is missing, empty, or invalid format, this is a VIOLATION with severity CRITICAL
            - Check the provider.npi field

            ## Benefit Schedule Checks:

            ### Check 1: Annual Maximum Limit
            - Standard PPO plan annual maximum: $1,500
            - If total_charges in financial section exceeds $1,500, mark as coverage issue
            - Issue type: EXCEEDS_ANNUAL_MAXIMUM

            ### Check 2: Procedure Coverage by CDT Code
            - Preventive care (CDT codes starting with D1): 100% coverage
            - Basic procedures (CDT codes starting with D2): 80% coverage
            - Major procedures (CDT codes starting with D6): 50% coverage
            - All other codes: NOT_COVERED

            ## Decision Logic:
            - APPROVED: No rule violations AND all procedures covered
            - REQUIRES_REVIEW: Minor violations (WARNING severity) OR coverage issues exist
            - REJECTED: Critical violations OR major coverage issues

            ## Recommended Actions:
            - AUTO_APPROVE: Clean claim, no issues
            - MANUAL_REVIEW: Has warnings or coverage issues that need human review
            - REQUEST_ADDITIONAL_INFO: Missing critical information
            - DENY_CLAIM: Critical violations that prevent processing

            Calculate estimated coverage based on procedure codes and coverage percentages.
            Always provide detailed explanations in the notes field.

            Return a properly structured JSON object with all required fields populated.
            Do not include ```json
            JSON example:
            \n
            """ + JsonSupport.encodeToString(VettingResult.createSampleApproved("12345"));

}