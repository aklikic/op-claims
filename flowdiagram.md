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
    AIO->>AIO: checking against rules and benefit schedules
    AIO->>AIO: computing payable amounts
    AIO->>AIO: identifying cases requiring human review
    AIO-->>BPM: status: completed, pending, HITL
    BPM-->>-Channel: HITL / claim processing status
end

rect rgb(240, 248, 255)
    Note over Channel, AIO: Claim HITL loop
    Channel->>BPM: HITL feedback
    BPM->>AIO: HITL feedback
    AIO->>-AIO: HITL evaluation and execution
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
ClaimInit_W->>+DataExtr_A: Document (per doc)
DataExtr_A->>-ClaimInit_W: Extracted data

ClaimInit_W->>+Verify_A: Claim form + extracted data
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
end
rect rgb(240, 248, 255)
    Note over ClaimProc_W, Vetting_T: Screening Execution and Evaluation Loop
    ClaimProc_W->>Vetting_A: checking against rules and benefit schedules
    Vetting_A->>Vetting_T: get claims history, policy details, <br> fee schedule, pre-authorisations,...
    Vetting_A->>ClaimProc_W: Vetting result
    
    ClaimProc_W->>Orch_A: Evaluate vetting result
    Orch_A->>ClaimProc_W: HITL or proceed
    ClaimProc_W->>ClaimProc_W: if HITL pause
end
rect rgb(240, 248, 255)
    Note over ClaimProc_W, Adjudication_T: Adjudication Execution and Evaluation Loop
    ClaimProc_W->>Adjudication_A: Compute payable amounts
    Adjudication_A->>Adjudication_T: get fee schedule, benefit packages, deductibles,...
    Screening_A->>ClaimProc_W: Compute result
    
    ClaimProc_W->>Orch_A: Evaluate compute result
    Orch_A->>ClaimProc_W: HITL or create Claim processing result
    ClaimProc_W->>ClaimProc_W: if HITL pause else end
end

rect rgb(240, 248, 255)
    Note over Orch_A, BPM: HITL Loop
    ClaimProc_W-->>BPM: HITL
    BPM->>HTTP: HITL feedback
    HTTP->>ClaimProc_W: HITL feedback (resume)
    ClaimProc_W->>Orch_A: Evaluate HITL feedback
    Orch_A->>ClaimProc_W: Next step (Screening|Vetting|Adjudication)
end

ClaimProc_W-->>-BPM: Claim processing result
```
Vetting and Adjudication Tools would be mocked APIs that would return static data.

## Scope options
These scope options define different levels of [AI Orchestrator](#ai-orchestrator) scope and required MVP mocks for Channel, BPM and Content Service Platform. 
### Option 1
This option includes full [AI Orchestrator](#ai-orchestrator) scope.
```mermaid
---
config:
  theme: redux-color
  look: handDrawn
---
sequenceDiagram
participant UI as UI
participant HTTP as HTTP Endpoint
participant S3 as CSP (S3 storage)
participant ClaimBPM_W as Claim BPM Mock Workflow
participant AIO as AI Orchestrator

UI->>HTTP: Submit claim info + document(s) [S3 links]
HTTP->>ClaimBPM_W: Start workflow per claim
HTTP->>UI: Accepted (Processing)

ClaimBPM_W->>ClaimBPM_W: Download docs from provided links
ClaimBPM_W->>AIO: Initiate claim [Claim info + document(s)]
AIO->>ClaimBPM_W: [Verification result, Claim form]

ClaimBPM_W->>AIO: Process claim form
AIO->>ClaimBPM_W: Claim processing result

UI->>HTTP: Query status
HTTP->>ClaimBPM_W: Get state
```
In the mock implementation document will already be uploaded to an S3 like storage so only links will need to be provided.<br>
UI will implement pull mechanism for querying claim status and Claim BPM Mock Workflow and AI Orchestrator communication will implement push (event driven) mechanism.

### Option 2
This option includes only `Claim processing` from [AI Orchestrator](#ai-orchestrator) scope.
```mermaid
---
config:
  theme: redux-color
  look: handDrawn
---
sequenceDiagram
participant UI as UI
participant HTTP as HTTP Endpoint
participant AIO as AI Orchestrator

UI->>HTTP: Submit verified claim form 
HTTP->>AIO: Process claim form
HTTP->>UI: Accepted (Processing)

UI->>HTTP: Query status
HTTP->>AIO: Get state
```