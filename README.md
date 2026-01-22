# 🦷 Dental Claims Processing System with AI Orchestration

An Akka SDK-based dental claims processing system demonstrating multi-agent AI orchestration, Human-in-the-Loop (HITL) workflows, and service-to-service eventing for automated claims adjudication.

## 🏗️ Architecture Overview

This system implements an automated dental claims processing pipeline with intelligent AI agents that handle screening, vetting, and adjudication processes, with human oversight when needed.

### System Components

1. **AI Orchestrator** (`ai-orchestrator/`) - Core intelligence engine with multi-agent workflow
2. **Channel BPM** (`channel-bpm/`) - Mock business process management system

## 🤖 AI Orchestration Workflow

The AI Orchestrator implements a sophisticated multi-agent system with dynamic orchestration and HITL capabilities:

```mermaid
sequenceDiagram
participant BPM as BPM
participant HTTP as HTTP Endpoint
participant ClaimProc_W as Claim Processing Workflow
participant ClaimProc_P as Claim Processing Producer
participant Orch_A as Orchestrator Agent
participant Hitl_A as HITL Feedback Orchestrator Agent
participant Screening_A as Screening Agent
participant Vetting_A as Vetting Agent
participant Vetting_T as Vetting Tools
participant Adjudication_A as Adjudication Agent
participant Adjudication_T as Adjudication Tools

BPM->>HTTP: Process claim form
HTTP->>+ClaimProc_W: Start workflow per claim

rect rgb(240, 248, 255)
    Note over ClaimProc_W, Screening_A: Screening Execution and Evaluation Loop
    ClaimProc_W->>Screening_A: Validating claim type and completeness
    Screening_A->>ClaimProc_W: Screening result

    ClaimProc_W->>Orch_A: Evaluate screening result
    Orch_A->>ClaimProc_W: HITL or proceed
    ClaimProc_W->>ClaimProc_W: if HITL pause
    ClaimProc_W-->>ClaimProc_P: HITL/status
    ClaimProc_P-->>BPM: HITL/status
end
rect rgb(240, 248, 255)
    Note over ClaimProc_W, Vetting_T: Vetting Execution and Evaluation Loop
    ClaimProc_W->>Vetting_A: checking against rules and benefit schedules
    Vetting_A->>Vetting_T: get claims history, policy details, <br> fee schedule, pre-authorisations,...
    Vetting_A->>ClaimProc_W: Vetting result

    ClaimProc_W->>Orch_A: Evaluate vetting result
    Orch_A->>ClaimProc_W: HITL or proceed
    ClaimProc_W->>ClaimProc_W: if HITL pause

    ClaimProc_W-->>ClaimProc_P: HITL/status
    ClaimProc_P-->>BPM: HITL/status
end
rect rgb(240, 248, 255)
    Note over ClaimProc_W, Adjudication_T: Adjudication Execution and Evaluation Loop
    ClaimProc_W->>Adjudication_A: Compute payable amounts
    Adjudication_A->>Adjudication_T: get fee schedule, <br> benefit packages, deductibles,...
    ClaimProc_W->>ClaimProc_W: Compute result

    ClaimProc_W->>Orch_A: Evaluate compute result
    Orch_A->>ClaimProc_W: HITL or create Claim processing result
    ClaimProc_W->>ClaimProc_W: if HITL pause else end

    ClaimProc_W-->>ClaimProc_P: HITL/status
    ClaimProc_P-->>BPM: HITL/status
end

rect rgb(240, 248, 255)
    Note over Hitl_A, BPM: HITL Loop
    ClaimProc_W-->>ClaimProc_P: HITL/status
    ClaimProc_P-->>BPM: HITL/status
    BPM->>HTTP: HITL feedback
    HTTP->>ClaimProc_W: HITL feedback (resume)
    ClaimProc_W->>Hitl_A: Evaluate HITL feedback
    Hitl_A->>ClaimProc_W: Next step (Screening|Vetting|Adjudication)
end
```

### AI Agents

1. **Screening Agent** - Validates claim type and completeness
2. **Vetting Agent** - Checks against business rules and benefit schedules
3. **Adjudication Agent** - Computes payable amounts and benefit calculations
4. **Orchestration Agent** - Evaluates progress and determines next steps
5. **HITL Feedback Processing Agent** - Processes human feedback and resumes automated workflow

### External Tools Integration

Each agent integrates with mock external services via Function Tools:

- **Provider Verification Service** - Validates healthcare providers
- **Claims History Service** - Retrieves previous claim records
- **Policy Details Service** - Accesses insurance policy information
- **Benefit Calculation Service** - Computes available benefits
- **Payment History Service** - Analyzes payment patterns
- **Coordination of Benefits Service** - Manages multiple insurance coverage

## 🎭 Demo Implementation & Mocks

For demonstration purposes, this implementation focuses on the **AI Orchestrator - Claim processing** scope with simplified mock services. The Channel and BPM components are mocked with a single service to demonstrate the complete flow without requiring full enterprise infrastructure.

### Mock Architecture

```mermaid
sequenceDiagram
participant UI as UI
participant HTTP as HTTP Endpoint
participant ClaimBPM_W as Claim BPM Mock Workflow
participant AIO_C as AI Orchestrator event consumer
participant AIO as AI Orchestrator HTTP Endpoint
participant Vetting_T as MCP Vetting Tools
participant Adjudication_T as MCP Adjudication Tools

UI->>HTTP: Submit verified claim form
HTTP->>ClaimBPM_W: Start workflow per claim
HTTP->>UI: Accepted (Processing)

ClaimBPM_W->>AIO: Process claim form
AIO->>ClaimBPM_W: claim accepted

AIO->>Vetting_T: get claims history, policy details, fee schedule, pre-authorisations,...
AIO->>Adjudication_T: get fee schedule, benefit packages, deductibles,...

AIO_C-->>ClaimBPM_W: Consume AI Orchestrator events and update HITL/status

UI->>HTTP: Query HITL/status
HTTP->>ClaimBPM_W: Get HITL/status

UI->>HTTP: HITL feedback
HTTP->>ClaimBPM_W: HITL feedback
ClaimBPM_W->>AIO: HITL feedback
AIO->>ClaimBPM_W: HITL feedback accepted
```

### What's Mocked

- **Channel Service** - Simplified to web UI and REST endpoints
- **Business Process Management (BPM)** - Mock workflow that simulates enterprise BPM systems
- **External Tools** - Mock APIs returning static data for:
  - Fee schedules and allowable amounts
  - Claims history and payment patterns
  - Policy details and benefit packages
  - Provider verification results
  - Coordination of benefits information

### What's NOT Mocked

- **AI Orchestration Logic** - Full multi-agent workflow with dynamic orchestration
- **HITL Integration** - Complete human-in-the-loop workflow capabilities
- **Service-to-Service Eventing** - Real event-driven communication between services
- **Workflow State Management** - Persistent workflow state with pause/resume capabilities

## 📋 Prerequisites

### Required Environment Variables

You must configure **one** of the following AI service API keys:

```bash
# For OpenAI (GPT models)
export OPENAI_API_KEY="your-openai-api-key-here"

# OR for Google AI (Gemini models)
export GOOGLE_AI_GEMINI_API_KEY="your-google-ai-api-key-here"
```

### System Requirements

- Java 21+
- Maven 3.8+
- Akka CLI (for deployment)

## 🚀 Quick Start

### 1. Build

```bash
# Build all modules
mvn clean install -DskipTests
```

### 2. Run Locally

Run ai-orchestrator service
```bash
 mvn clean compile exec:java -pl ai-orchestrator
```
Run channel-bpm mock service
```bash
 mvn clean compile exec:java -pl channel-bpm
```

## 🧪 Testing


### Sample Test Claims

The system includes sample dental claim data:

- `data/sample_dental_claim.json` - Standard claim for testing (should always be approved)
- `data/sample_dental_claim_hitl.json` - HITL test claim with missing pre-authorization

#### HITL Test Scenario

The `sample_dental_claim_hitl.json` is specifically designed to trigger HITL for **one single issue**:
- **Missing Pre-authorization**: Claim has `"pre_authorization_number": null` for periodontal procedures D4341+D4342 ($700 total)

All other validation aspects are valid:
- ✅ Provider NPI (9876543210) is verified and in network (Dr. Maria Rodriguez, trust score 9)
- ✅ Policy (POL-789123) is active with sufficient benefits ($2,850 remaining)
- ✅ All procedure codes (D4341, D4342, D0180) are covered under periodontal range
- ✅ Patient has appropriate claims history with previous periodontal treatment
- ✅ X-rays and clinical documentation are provided
- ✅ Data quality score is high (95%), only missing pre-authorization
- ✅ Total claim ($825) is well within benefit limits
- ✅ No coordination of benefits complexity (primary coverage only)

The VettingAgent has explicit rules to flag procedures D4341+D4342 when exceeding $500 total without pre-authorization.

#### HITL Resolution

To resolve the HITL claim, submit feedback confirming pre-authorization: `Verified with provider - pre-authorization is not required for these specific procedures under the patient's current benefit plan. Claim can proceed to adjudication.`

```bash
curl -X POST http://localhost:9001/bpm/claims/{claimId}/hitl-feedback \
  -H "Content-Type: application/json" \
  -d '{
    "feedback": "Verified with provider - pre-authorization is not required for these specific procedures under the patient's current benefit plan. Claim can proceed to adjudication."
  }'
```

After HITL feedback, the claim should proceed to automated approval.

### Run Unit Tests

```bash
# Test all modules
mvn test
```

## 📡 API Reference

### AI Orchestrator Endpoints

```bash
# Submit a claim for processing
curl -X POST http://localhost:9010/claims/{claimId}/submit \
  -H "Content-Type: application/json" \
  -d @data/sample_dental_claim.json

# Get claim processing status
curl -X GET http://localhost:9010/claims/{claimId}

# Submit HITL feedback
curl -X POST http://localhost:9010/claims/{claimId}/hitl-feedback \
  -H "Content-Type: application/json" \
  -d '{"claimId": "CLM-123", "feedback": "Approved with conditions"}'
```

### Channel BPM Endpoints

```bash
# Submit sample claim via BPM
curl -X POST http://localhost:9001/bmp/claims/submit-sample \
  -H "Content-Type: application/json"

# Submit predefined sample claim (standard claim that should pass)
curl -X POST "http://localhost:9001/bpm/claims/submit-predefined-sample?json_name=sample_dental_claim.json" \
  -H "Content-Type: application/json"

# Submit predefined sample claim (complex claim that triggers HITL)
curl -X POST "http://localhost:9001/bpm/claims/submit-predefined-sample?json_name=sample_dental_claim_hitl.json" \
  -H "Content-Type: application/json"

# Check claim status through BPM
curl -X GET http://localhost:9001/bpm/claims/{claimId}/status

# Submit HITL feedback through BPM
curl -X POST http://localhost:9001/bpm/claims/{claimId}/hitl-feedback \
  -H "Content-Type: application/json" \
  -d '{"feedback": "Approved for payment"}'
```

## 🎛️ Web Interface Usage

### Channel BPM Monitor

Access the web interface at http://localhost:9001 for comprehensive claim processing monitoring and management.

#### Claim Submission Options:
1. **Submit Sample Claim** - Submits a dynamically generated test claim
2. **Submit Standard Claim** - Submits a predefined claim that should auto-approve (`sample_dental_claim.json`)
3. **Submit HITL Claim** - Submits a predefined claim that triggers human review (`sample_dental_claim_hitl.json`)

#### Monitoring Features:
- **Manual Claim Tracking** - Enter any claim ID to monitor existing claims
- **Real-time Status Polling** - Automatic updates every 3 seconds with visual polling indicator
- **Live Status Display** - Shows current claim status, stage, and last updated timestamp
- **Status History** - Complete timeline of claim progression through all stages

#### Human-in-the-Loop (HITL) Interface:
- **HITL Detection** - Automatically displays review panel when human intervention required
- **Interactive Feedback** - Text area for entering decisions and feedback
- **Question Display** - Shows specific questions or issues requiring human review
- **Feedback Submission** - Direct submission of human decisions back to the workflow

#### Visual Features:
- **Status Badges** - Color-coded status indicators (submitted, screening, vetting, adjudication, etc.)
- **Error Display** - Shows error messages when processing fails
- **Alert System** - Real-time notifications for actions and status changes
- **Responsive Design** - Works on desktop and mobile devices
- **Auto-populate** - Claim IDs automatically filled when submitting test claims