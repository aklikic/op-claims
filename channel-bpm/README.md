# Submit a claim

```shell
curl -X POST http://localhost:9001/bpm/claims/123/submit \
-H "Content-Type: application/json" \
-H "akka-debug-id: 7" \
-d @data/sample_dental_claim.json
```

# Submit HITL feedback

```shell
curl -X POST http://localhost:9001/bpm/claims/123/hitl-feedback \
-H "Content-Type: application/json" \
-H "akka-debug-id: 7" \
-d '{"feedback": "Approved"}'
```

# Simulate AI Orchestrator processing

```shell
curl -X POST http://localhost:9001/ai-orchestrator/mock/claims/123/status \
-H "Content-Type: application/json" \
-H "akka-debug-id: 7" \
-d '{"status": "PROCESSING"}'
```

# Complete processing

```shell
curl -X POST http://localhost:9001/ai-orchestrator/mock/claims/123/status \
-H "Content-Type: application/json" \
-H "akka-debug-id: 7" \
-d '{"status": "COMPLETED"}'
```

# Simulate HITL request

```shell
curl -X POST http://localhost:9001/ai-orchestrator/mock/claims/123/hitl \
-H "Content-Type: application/json" \
-H "akka-debug-id: 7" \
-d '{"question": "Please verify the treatment codes"}'
```




