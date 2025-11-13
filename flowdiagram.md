# Out-Patient Claim AI Process
## High level sequence flow
This represents high level Claim processing flow. Different scope options are defined in [Scope Options](#scope-options).
```mermaid
---
config:
  theme: redux-color
  look: handDrawn
---
sequenceDiagram
participant Channel as Channel
participant BPM as BPM
participant AIO as AI Orchestrator
participant CSP as Content Service Platform

rect rgb(240, 248, 255)
Note over Channel, AIO: Claim initialisation
    Channel->>+AIO: Initiate claim [Claim info + document(s)]
    AIO->>AIO: Documents OCR
    AIO->>AIO: Populate a claim form from documents content
    AIO->>AIO: Verify claim form against business rules
    AIO->>-Channel: Claim form or an error
end

rect rgb(240, 248, 255)
    Note over Channel, CSP: Claim process
    Channel->>+BPM: Claim process (claim info + document(s))
    BPM->>CSP: Store documents
    BPM->>+AIO: Submit a claim form
    AIO->>AIO: validating claim type and completeness
    AIO-->>BPM: HITL/status
    BPM-->>Channel: HITL/status
    AIO->>AIO: checking against rules and benefit schedules
    AIO-->>BPM: HITL/status
    BPM-->>Channel: HITL/status
    AIO->>AIO: computing payable amounts
    AIO-->>BPM: HITL/status
    BPM-->>-Channel: HITL / status
    Channel->>BPM: HITL feedback
    BPM->>AIO: HITL feedback
    AIO->>-AIO: HITL feedback evaluation and execution
end

```
## AI Orchestrator
AI Orchestrator scope consist of:
- claim initiation
- claim processing
### Claim initiation flow
```mermaid
---
config:
  theme: redux-color
  look: handDrawn
---
sequenceDiagram
participant Channel as Channel
participant HTTP as HTTP Endpoint
participant ClaimInit_W as Claim Initiation Workflow
participant CInit_W as Claim Initiation Workflow
participant DataExtr_A as Data Extraction Agent
participant Verify_A as Verification Agent

Channel->>HTTP: Initiate claim [claim info + claim document(s)]
HTTP->>+ClaimInit_W: Start workflow per claim

ClaimInit_W->>CSP: Download document
ClaimInit_W->>OCR: Extract text (for all docs)
ClaimInit_W->>+DataExtr_A: Claim info + Extracted text from all docs
DataExtr_A->>-ClaimInit_W: Pre-filled claim form

ClaimInit_W->>+Verify_A: claim form
Verify_A->>-ClaimInit_W: Verification result

ClaimInit_W-->>-Channel: [Verification result, Claim form]
```

### Claim processing flow
```mermaid
---
config:
  theme: redux-color
  look: handDrawn
---
sequenceDiagram
participant BPM as BPM
participant HTTP as HTTP Endpoint
participant ClaimProc_W as Claim Processing Workflow
participant ClaimProc_P as Claim Processing Producer
participant Orch_A as Orchestrator Agent 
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
    Adjudication_A->>Adjudication_T: get fee schedule, benefit packages, deductibles,...
    Screening_A->>ClaimProc_W: Compute result
    
    ClaimProc_W->>Orch_A: Evaluate compute result
    Orch_A->>ClaimProc_W: HITL or create Claim processing result
    ClaimProc_W->>ClaimProc_W: if HITL pause else end

    ClaimProc_W-->>ClaimProc_P: HITL/status
    ClaimProc_P-->>BPM: HITL/status
end

rect rgb(240, 248, 255)
    Note over Orch_A, BPM: HITL Loop
    ClaimProc_W-->>ClaimProc_P: HITL/status
    ClaimProc_P-->>BPM: HITL/status
    BPM->>HTTP: HITL feedback
    HTTP->>ClaimProc_W: HITL feedback (resume)
    ClaimProc_W->>Orch_A: Evaluate HITL feedback
    Orch_A->>ClaimProc_W: Next step (Screening|Vetting|Adjudication)
end

```
Vetting and Adjudication Tools would be mocked APIs that would return static data.

## Mocks
For demo purposes only the [AI Orchestrator - Claim processing](#claim-processing-flow) scope will be implemented. Channel, BPM will be mocked with one service described in the following flow. <br>
Due to not implementing  [AI Orchestrator - Claim initiation](#claim-initiation-flow) scope, `Content Service Platform` is not required.<br>
```mermaid
---
config:
  theme: redux-color
  look: handDrawn
---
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

AIO->>Vetting_T: get claims history, policy details, <br> fee schedule, pre-authorisations,...
AIO->>Adjudication_T: get fee schedule, benefit packages, deductibles,...

AIO_C-->>ClaimBPM_W: Consume AI Orchestrator events and update HITL/status

UI->>HTTP: Query HITL/status
HTTP->>ClaimBPM_W: Get HITL/status

UI->>HTTP: HITL feedback
HTTP->>ClaimBPM_W: HITL feedback
ClaimBPM_W->>AIO: HITL feedback
AIO->>ClaimBPM_W: HITL feedback accepted

```