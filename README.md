# 🦷 Dental Claims Processing System with AI Orchestration

A comprehensive Akka SDK-based dental claims processing system demonstrating multi-agent AI orchestration, Human-in-the-Loop (HITL) workflows, and service-to-service eventing for automated claims adjudication.

## 🏗️ Architecture Overview

This system implements an automated dental claims processing pipeline with intelligent AI agents that handle screening, vetting, and adjudication processes, with human oversight when needed.

### System Components

1. **AI Orchestrator** (`ai-orchestrator/`) - Core intelligence engine with multi-agent workflow
2. **Channel BPM** (`channel-bpm/`) - Mock business process management system
3. **API Module** (`api/`) - Shared data models and interfaces

### High-Level Process Flow

```mermaid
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

## 🤖 AI Orchestration Workflow

The AI Orchestrator implements a sophisticated multi-agent system with dynamic orchestration and HITL capabilities:

```mermaid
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
    Vetting_A->>Vetting_T: get claims history, policy details, fee schedule, pre-authorisations,...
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
    ClaimProc_W->>ClaimProc_W: Compute result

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
- **Content Service Platform** - Not required since claim initiation scope is excluded
- **External Tools** - Mock APIs returning static data for:
  - Fee schedules and allowable amounts
  - Claims history and payment patterns
  - Policy details and benefit packages
  - Provider verification results
  - Coordination of benefits information

### What's Real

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

### 1. Clone and Build

```bash
git clone <repository-url>
cd op-claims

# Build all modules
mvn clean install
```

### 2. Configure API Keys

Choose your AI provider and set the corresponding environment variable:

```bash
# For OpenAI
export OPENAI_API_KEY="sk-your-openai-key"

# OR for Google AI
export GOOGLE_AI_GEMINI_API_KEY="your-gemini-key"
```

### 3. Run Locally

Start both services in separate terminals:

```bash
# Terminal 1: Start AI Orchestrator (Port 9020)
cd ai-orchestrator
mvn compile exec:java

# Terminal 2: Start Channel BPM (Port 9021)
cd channel-bpm
mvn compile exec:java
```

### 4. Access Web Interfaces

- **AI Orchestrator**: http://localhost:9020 (if available)
- **Channel BPM Monitor**: http://localhost:9021

## 🧪 Testing

### Run Unit Tests

```bash
# Test all modules
mvn test

# Test specific module
cd ai-orchestrator
mvn test

# Test with specific profile
mvn test -P integration-tests
```

### Sample Test Claims

The system includes sample dental claim data:

- `data/sample_dental_claim.json` - Standard claim for testing
- `data/sample_dental_claim_hitl.json` - Complex claim that triggers HITL

### Integration Testing

```bash
# Run integration tests with Awaitility for async workflows
mvn test -Dtest=*IntegrationTest

# Run workflow tests with mocked AI responses
mvn test -Dtest=ClaimsProcessingWorkflowMockedTest
```

## 🔧 Configuration

### Application Properties

Key configuration files:

- `ai-orchestrator/src/main/resources/application.conf` - AI Orchestrator settings
- `channel-bpm/src/main/resources/application.conf` - BPM service settings

The system automatically detects AI providers based on environment variables and uses GPT-4 for OpenAI or Gemini Pro for Google AI by default.

## 📡 API Reference

### AI Orchestrator Endpoints

```bash
# Submit a claim for processing
curl -X POST http://localhost:9020/claims/{claimId}/submit \
  -H "Content-Type: application/json" \
  -d @data/sample_dental_claim.json

# Get claim processing status
curl -X GET http://localhost:9020/claims/{claimId}

# Submit HITL feedback
curl -X POST http://localhost:9020/claims/{claimId}/hitl-feedback \
  -H "Content-Type: application/json" \
  -d '{"claimId": "CLM-123", "feedback": "Approved with conditions"}'
```

### Channel BPM Endpoints

```bash
# Submit sample claim via BPM
curl -X POST http://localhost:9021/bpm/claims/submit-sample \
  -H "Content-Type: application/json"

# Check claim status through BPM
curl -X GET http://localhost:9021/bpm/claims/{claimId}/status

# Submit HITL feedback through BPM
curl -X POST http://localhost:9021/bpm/claims/{claimId}/hitl-feedback \
  -H "Content-Type: application/json" \
  -d '{"feedback": "Approved for payment"}'
```

## 🎛️ Web Interface Usage

### Channel BPM Monitor

1. **Navigate** to http://localhost:9021
2. **Submit Sample Claim** - Click to automatically submit a test claim
3. **Monitor Status** - View real-time claim processing status
4. **HITL Interaction** - Provide human feedback when required
5. **Status History** - Track claim progression through all stages

### Features:

- Real-time polling of claim status
- Visual status badges with color coding
- HITL panel for human intervention
- Automatic claim ID population
- Status history tracking

## ☁️ Deployment

### Deploy to Akka Cloud

1. **Install Akka CLI**:
   ```bash
   # macOS
   brew install lightbend/brew/akka

   # Or download from https://doc.akka.io/reference/cli/
   ```

2. **Authenticate**:
   ```bash
   akka auth login
   ```

3. **Deploy AI Orchestrator**:
   ```bash
   cd ai-orchestrator
   mvn clean install -DskipTests
   akka service deploy ai-orchestrator ai-orchestrator:latest --push
   ```

4. **Deploy Channel BPM**:
   ```bash
   cd channel-bpm
   mvn clean install -DskipTests
   akka service deploy channel-bpm channel-bpm:latest --push
   ```

5. **Configure Environment Variables**:
   ```bash
   # Set AI API key in Akka Console
   akka service env-vars set ai-orchestrator OPENAI_API_KEY=your-key
   # OR
   akka service env-vars set ai-orchestrator GOOGLE_AI_GEMINI_API_KEY=your-key
   ```

### Environment-Specific Configuration

Create environment-specific configuration:

```bash
# Development
akka service deploy ai-orchestrator ai-orchestrator:dev-tag --env development

# Production
akka service deploy ai-orchestrator ai-orchestrator:prod-tag --env production
```

## 🔍 Monitoring and Observability

### Service Health Checks

```bash
# Check AI Orchestrator health
curl http://localhost:9020/health

# Check Channel BPM health
curl http://localhost:9021/health
```

### Metrics and Logging

- **Akka Management**: Integrated health checks and readiness probes
- **Structured Logging**: JSON-formatted logs for observability
- **Distributed Tracing**: Request correlation across services
- **Custom Metrics**: Claim processing metrics and HITL statistics

### Service-to-Service Eventing

The system implements comprehensive eventing:

```java
// ClaimsProcessingStateConsumer subscribes to workflow state changes
@Component(id = "claims-processing-state-consumer")
@Consume.FromWorkflow(ClaimsProcessingWorkflow.class)
public class ClaimsProcessingStateConsumer extends Consumer {
    public Effect onUpdate(ClaimsProcessingState state) {
        // Maps domain events to API events for downstream consumption
        ClaimProcessingEvent event = mapStateToEvent(state);
        return effects().produce(event).done();
    }
}
```

## 🛠️ Development

### Project Structure

```
op-claims/
├── api/                           # Shared data models and interfaces
│   ├── src/main/java/
│   │   └── com/example/api/
│   │       ├── DentalClaim.java          # Claim data model
│   │       ├── ProcessingStatus.java    # Status enumeration
│   │       └── ClaimProcessingEvent.java # Event interfaces
├── ai-orchestrator/               # Core AI processing engine
│   ├── src/main/java/
│   │   └── com/example/aiorch/
│   │       ├── application/              # Application layer
│   │       │   ├── ClaimsProcessingWorkflow.java    # Main workflow
│   │       │   ├── ClaimsOrchestrationAgent.java    # Progress evaluator
│   │       │   ├── HITLFeedbackProcessingAgent.java # Human feedback processor
│   │       │   ├── ScreeningAgent.java              # Completeness validator
│   │       │   ├── VettingAgent.java                # Business rules checker
│   │       │   ├── AdjudicationAgent.java           # Payment calculator
│   │       │   └── ClaimsProcessingStateConsumer.java # Event consumer
│   │       ├── domain/                   # Domain models
│   │       └── infrastructure/           # External integrations
├── channel-bpm/                   # Mock BPM service
│   ├── src/main/java/
│   │   └── com/example/channelbpm/
│   │       ├── application/
│   │       │   ├── ClaimBPMWorkflow.java # BPM workflow
│   │       │   └── ClaimProcessingEndpoint.java # REST API
│   │       └── infrastructure/
│   └── src/main/resources/
│       └── static-resources/
│           └── index.html          # Web monitoring interface
└── data/                          # Sample test data
    ├── sample_dental_claim.json    # Standard test claim
    └── sample_dental_claim_hitl.json # HITL-triggering claim
```

### Adding New Agents

1. **Create Agent Class**:
   ```java
   @Component(id = "new-agent")
   @AgentRole("worker")
   public class NewAgent extends Agent {
       public Effect<ResultType> processTask(InputType input) {
           return effects()
               .systemMessage("Your agent instructions")
               .tools(externalService) // Optional external tools
               .userMessage("Task: " + JsonSupport.encodeToString(input))
               .responseAs(ResultType.class)
               .thenReply();
       }
   }
   ```

2. **Integrate with Workflow**:
   ```java
   // Add to ClaimsProcessingWorkflow
   .call(NewAgent::processTask)
   .andThen(newResult -> /* handle result */)
   ```

3. **Add External Tools** (if needed):
   ```java
   @FunctionTool("tool-name")
   public String externalServiceCall(String parameter) {
       // Mock or real external service integration
       return JsonSupport.encodeToString(result);
   }
   ```

### Testing Patterns

```java
// Test with mock AI responses
@Test
public void testAgentWithMockResponse() {
    TestModelProvider mockModel = TestModelProvider.of("Mock AI response");

    var result = componentClient
        .forAgent()
        .inSession(sessionId)
        .withModel(mockModel)
        .method(MyAgent::processTask)
        .invoke(testInput);

    assertEquals(expectedResult, result);
}

// Test async workflows
@Test
public void testWorkflowWithAwaitility() {
    // Start workflow
    componentClient.forWorkflow(workflowId)
        .method(ClaimsProcessingWorkflow::submitClaim)
        .invoke(testClaim);

    // Wait for completion
    Awaitility.await()
        .atMost(Duration.ofMinutes(2))
        .until(() -> {
            var result = componentClient.forWorkflow(workflowId)
                .method(ClaimsProcessingWorkflow::getClaimResult)
                .invoke();
            return result.processingStatus() == ProcessingStatus.COMPLETED;
        });
}
```

## 🤝 Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

### Code Style

- Follow Java 21 best practices
- Use Akka SDK patterns and conventions
- Include comprehensive tests for new features
- Document AI agent prompts and expected behaviors

## 📄 License

This project is licensed under the Apache License 2.0 - see the [LICENSE](LICENSE) file for details.

## 🔗 Additional Resources

- [Akka SDK Documentation](https://doc.akka.io/sdk/)
- [AI Agent Development Guide](https://doc.akka.io/concepts/ai-agents.html)
- [Workflow Orchestration](https://doc.akka.io/concepts/workflows.html)
- [Service-to-Service Eventing](https://doc.akka.io/concepts/eventing.html)
- [Human-in-the-Loop Patterns](https://doc.akka.io/patterns/hitl.html)

## 🆘 Troubleshooting

### Common Issues

1. **AI API Key Issues**:
   ```bash
   # Verify environment variable is set
   echo $OPENAI_API_KEY
   echo $GOOGLE_AI_GEMINI_API_KEY
   ```

2. **Port Conflicts**:
   ```bash
   # Check what's running on ports
   lsof -i :9020
   lsof -i :9021
   ```

3. **Maven Build Issues**:
   ```bash
   # Clean and rebuild
   mvn clean install -U
   ```

4. **HITL Not Triggering**:
   - Use `sample_dental_claim_hitl.json` which has complex conditions
   - Check agent prompts for HITL trigger conditions
   - Verify orchestration evaluation logic

### Support

For questions and support:
- Create an issue in the repository
- Check [Akka SDK Documentation](https://doc.akka.io/sdk/)
- Join the [Akka Community](https://akka.io/community/)