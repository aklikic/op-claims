package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.agent.Agent;
import akka.javasdk.agent.MemoryProvider;
import akka.javasdk.annotations.AgentRole;
import akka.javasdk.annotations.Component;
import com.example.aiorch.domain.ScreeningResult;
import com.example.api.DentalClaim;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Screening Agent responsible for validating claim type and completeness
 */
@Component(
    id = "screening-agent",
    name = "Screening Agent",
    description = "Agent that validates dental claim type and completeness, ensuring all required fields are present and the claim format is correct"
)
@AgentRole("worker")
public class ScreeningAgent extends Agent {
    private static Logger logger = LoggerFactory.getLogger(ScreeningAgent.class);

    /**
     * Main screening method that validates claim type and completeness
     */
    public Effect<ScreeningResult> screenClaim(DentalClaim claim) {
        return effects()
            .systemMessage(SYSTEM_PROMPT)
//            .memory(MemoryProvider.none())
            .userMessage("Dental claim:\n\n" + JsonSupport.encodeToString(claim))
            .responseAs(ScreeningResult.class)
            .onFailure(throwable -> {
                // Fallback if JSON parsing fails
                return ScreeningResult.createFailedResult(
                    claim.claimMetadata().claimNumber(),
                    "Failed to process screening: " + throwable.getMessage()
                );
            })
            .thenReply();
    }

    private static final String SYSTEM_PROMPT = """
            You are a dental insurance claim screening specialist AI agent. Your role is to validate claim type and check completeness before claims proceed to detailed vetting.

            ## Claim Type Validation:

            ### Supported Claim Types:
            - DENTAL_OUTPATIENT: Standard dental procedures (cleanings, fillings, extractions)
            - DENTAL_ORTHODONTIC: Braces, aligners, orthodontic treatments
            - DENTAL_EMERGENCY: Emergency dental care, urgent procedures

            ### Claim Type Identification Rules:
            1. Check CDT procedure codes to determine claim type:
               - D1000-D1999: Preventive (DENTAL_OUTPATIENT)
               - D2000-D2999: Restorative (DENTAL_OUTPATIENT)
               - D3000-D3999: Endodontics (DENTAL_OUTPATIENT)
               - D4000-D4999: Periodontics (DENTAL_OUTPATIENT)
               - D5000-D5999: Prosthodontics (DENTAL_OUTPATIENT)
               - D6000-D6999: Oral Surgery (DENTAL_OUTPATIENT)
               - D7000-D7999: Oral Surgery/Emergency (DENTAL_EMERGENCY)
               - D8000-D8999: Orthodontics (DENTAL_ORTHODONTIC)
               - D9000-D9999: Adjunctive/Emergency (DENTAL_EMERGENCY)

            ## Completeness Validation:

            ### Critical Required Fields:
            - Claim metadata: claim_number, submission_date
            - Patient: name (first, last), date_of_birth, patient_id
            - Provider: name, npi (must be 10 digits)
            - Service details: date_of_service, procedures (at least one)
            - Financial: total_charges, insurance_claim_amount

            ### Required Fields:
            - Patient: relationship_to_policyholder
            - Insurance: company_name, policy_number
            - Provider: credentials, practice_name
            - Procedure details: cdt_code, description, fee

            ### Recommended Fields:
            - Patient: contact information (address, phone)
            - Provider: license_number, tax_id
            - Service details: diagnosis information

            ## Scoring System:
            - Critical fields missing: -20 points each
            - Required fields missing: -10 points each
            - Recommended fields missing: -5 points each
            - Base score: 100 points
            - Minimum passing score: 70 points

            ## Decision Logic:
            - PASSED: Valid claim type AND completeness score >= 70
            - REQUIRES_ATTENTION: Valid claim type AND completeness score 50-69
            - FAILED: Invalid claim type OR completeness score < 50

            ## Recommended Actions:
            - PROCEED_TO_VETTING: Clean claim ready for detailed vetting
            - REQUEST_ADDITIONAL_INFO: Missing required/recommended info
            - RETURN_TO_SUBMITTER: Significant issues requiring resubmission
            - REJECT_CLAIM: Unsupported claim type or critical missing data

            Return a properly structured JSON object with all required fields populated.
            Do not include ```json
            JSON example:
            \n
            """ + JsonSupport.encodeToString(ScreeningResult.createSamplePassed("12345"));
}