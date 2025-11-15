# AI Orchestrator - Dental Claims Processing System

This AI Orchestrator implements a dynamic multi-agent workflow for dental claims processing with Human-in-the-Loop (HITL) capabilities.

## API Usage Examples

The following curl commands demonstrate how to interact with the Claims Processing API:

### 1. Submit a Dental Claim

```shell

# Submit a dental claim using the sample data file
curl -X POST http://localhost:9020/claims/CLM-2024-10-789456/submit \
  -H "Content-Type: application/json" \
  -d @../data/sample_dental_claim.json
```

### 2. Check Claim Processing Status

```shell

# Get current claim processing status
curl -X GET http://localhost:9020/claims/CLM-2024-10-789456 \
  -H "Accept: application/json"
```

### 3. Submit HITL Feedback - Approval

```shell

# Submit human approval feedback
curl -X POST http://localhost:9020/claims/CLM-2024-10-789456/hitl-feedback \
  -H "Content-Type: application/json" \
  -d '{
  "claimId": "CLM-2024-10-789456",
  "feedback": "Human reviewer approved the policy exception. The patient has complex medical history that justifies the extended treatment. Proceed with full coverage as per policy section 4.3.2 for medical necessity exemptions."
}'
```

### 4. Submit HITL Feedback - Approval with Conditions

```shell

# Submit conditional approval
curl -X POST http://localhost:9020/claims/CLM-2024-10-789456/hitl-feedback \
  -H "Content-Type: application/json" \
  -d '{
  "claimId": "CLM-2024-10-789456",
  "feedback": "Approved with 80% coverage instead of standard 50% due to verified medical necessity. Apply senior care discount per policy guidelines."
}'
```

### 5. Submit HITL Feedback - Rejection

```shell

# Submit rejection feedback
curl -X POST http://localhost:9020/claims/CLM-2024-10-789456/hitl-feedback \
  -H "Content-Type: application/json" \
  -d '{
  "claimId": "CLM-2024-10-789456",
  "feedback": "Claim rejected. Procedure not covered under current plan. Patient needs to upgrade to premium plan or pay out-of-pocket."
}'
```

### 6. Submit HITL Feedback - Request More Information

```shell

# Request additional documentation
curl -X POST http://localhost:9020/claims/CLM-2024-10-789456/hitl-feedback \
  -H "Content-Type: application/json" \
  -d '{
  "claimId": "CLM-2024-10-789456",
  "feedback": "Additional documentation required. Please provide pre-authorization approval and detailed treatment justification from attending physician."
}'
```