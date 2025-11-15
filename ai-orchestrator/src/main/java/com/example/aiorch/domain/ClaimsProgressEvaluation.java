package com.example.aiorch.domain;

/**
 * Represents the orchestrator's evaluation of the current claims processing progress.
 */
public record ClaimsProgressEvaluation(
    BooleanAnswer isClaimProcessed,
    BooleanAnswer isInLoop,
    BooleanAnswer isProgressBeingMade,
    BooleanAnswer isHITL,
    StringAnswer nextAgent,
    StringAnswer instruction
) {}