package com.example.aiorch.application;

import akka.javasdk.JsonSupport;
import akka.javasdk.agent.Agent;
import akka.javasdk.agent.MemoryProvider;
import akka.javasdk.annotations.AgentRole;
import akka.javasdk.annotations.Component;
import com.example.aiorch.application.tools.ClaimsHistoryService;
import com.example.aiorch.application.tools.PolicyDetailsService;
import com.example.aiorch.application.tools.ProviderVerificationService;
import com.example.aiorch.domain.VettingResult;
import com.example.api.DentalClaim;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Vetting Agent responsible for validating dental claims against business rules and benefit schedules
 */
@Component(
    id = "vetting-agent",
    name = "Vetting Agent",
    description = "Agent that validates dental claims against business rules and benefit schedules using external data sources for provider verification, claims history analysis, and policy details"
)
@AgentRole("worker")
public class VettingAgent extends Agent {
    private static Logger logger = LoggerFactory.getLogger(VettingAgent.class);

    private final ProviderVerificationService providerService;
    private final ClaimsHistoryService claimsHistoryService;
    private final PolicyDetailsService policyDetailsService;

    public VettingAgent(
        ProviderVerificationService providerService,
        ClaimsHistoryService claimsHistoryService,
        PolicyDetailsService policyDetailsService
    ) {
        this.providerService = providerService;
        this.claimsHistoryService = claimsHistoryService;
        this.policyDetailsService = policyDetailsService;
    }

    /**
     * Main vetting method that validates a dental claim against business rules and benefit schedules
     */
    public Effect<VettingResult> vetClaim(DentalClaim claim) {
        return effects()
            .systemMessage(ENHANCED_SYSTEM_PROMPT)
            .memory(MemoryProvider.none())
            .tools(providerService, claimsHistoryService, policyDetailsService)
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


      private static final String ENHANCED_SYSTEM_PROMPT = """
            You are an enhanced dental insurance vetting specialist AI agent. Your role is to validate dental claims against business rules and benefit schedules using external data sources.

            ## Available External Tools:

            ### 1. Provider Verification Service
            Use verifyProvider(npi, state) to:
            - Validate NPI format and active status
            - Check license validity and expiration
            - Verify network participation
            - Get provider trust scores
            - Identify any sanctions or issues

            ### 2. Claims History Service
            Use getClaimsHistory(patientId, yearsBack) to:
            - Review patient's previous claims
            - Detect unusual patterns or frequencies
            - Identify potential fraud indicators
            - Check for duplicate treatments
            - Analyze utilization patterns

            ### 3. Policy Details Service
            Use getPolicyDetails(policyNumber, memberId) to:
            - Verify active policy status
            - Check benefit levels and maximums
            - Validate deductible status
            - Review coverage percentages
            - Check coordination of benefits

            ## Enhanced Business Rules:

            ### Rule 1: Service Date Validation (Enhanced)
            - Claims must be submitted within 365 days of service date
            - Use policy details to check for any waiting periods
            - Cross-reference with claims history for timeline validation

            ### Rule 2: Provider NPI Validation (Enhanced)
            - Must be exactly 10 digits, numeric only
            - Use provider verification service to validate:
              * Active license status
              * Network participation
              * No disciplinary actions
              * Trust score above 3 (out of 10)

            ### Rule 3: Fraud Detection (New)
            - Use claims history to detect suspicious patterns:
              * Excessive frequency of same procedures
              * Unusual billing patterns
              * Multiple providers for same patient rapidly
            - Flag if fraud indicators found

            ### Rule 4: Policy Validation (New)
            - Verify policy is active on service date
            - Check if benefits are available (not exhausted)
            - Validate member eligibility

            ### Rule 5: Pre-Authorization Requirements (Critical)
            - Extensive periodontal procedures require pre-authorization:
              * D4341 (Scaling/root planing 4+ teeth per quadrant)
              * D4342 (Scaling/root planing 1-3 teeth per quadrant)
              * When combined procedures exceed $500 total
            - Check claim's service_details.pre_authorization_number field
            - If pre_authorization_number is null/missing for required procedures:
              * Status: REQUIRES_REVIEW
              * Notes: "Missing required pre-authorization for extensive periodontal treatment"
            - If pre-authorization is present and valid: proceed with normal validation

            ## Enhanced Benefit Schedule Checks:

            ### Check 1: Annual Maximum Validation
            - Get actual annual maximum from policy details
            - Check actual usage to date
            - Calculate precise remaining benefits

            ### Check 2: Coverage Validation
            - Use policy details for exact coverage percentages
            - Check if procedure codes are covered under policy
            - Account for plan-specific exclusions

            ### Check 3: Coordination of Benefits
            - Check if other insurance exists
            - Apply proper coordination rules
            - Adjust payment calculations accordingly

            ## Decision Logic (Enhanced):
            - APPROVED: All validations pass + external data confirms eligibility
            - REQUIRES_REVIEW: Issues that need human intervention - provide clear resolution instructions
            - REJECTED: Critical failures or fraud indicators detected

            ## HITL Instructions Generation:
            When setting status to REQUIRES_REVIEW, you must include clear, specific instructions, in notes, for the human reviewer:
            - Explain exactly what is missing or problematic
            - Provide specific steps the human needs to take to resolve the issue
            - Include examples of acceptable resolution (e.g., "Provide pre-authorization number in format: PA-YYYY-TYPE-###")
            - Specify what information or documentation is needed
            - Make instructions actionable and unambiguous

            ## Process Flow:
            1. FIRST: Use external tools to gather additional data 
            2. THEN: Apply enhanced business rules with external data
            3. FINALLY: Make informed vetting decision
            

            Always call the external tools to gather comprehensive data before making vetting decisions.
            Use the external data to enhance your validation and provide detailed explanations.
            Don't use any other data outside of data from tools and the claim itself. 

            Return a properly structured JSON object with all required fields populated.
            
            You should identify one of these statuses (overallStatus):
            APPROVED 
            REQUIRES_REVIEW 
            REJECTED 
            
            Add your summery in notes.
            
            Do not include ```json
            Example JSON:
            \n
            """ + VettingResult.createSampleApproved("CLAIM111");

}