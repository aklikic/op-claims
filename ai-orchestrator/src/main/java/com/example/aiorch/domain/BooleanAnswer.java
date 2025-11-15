package com.example.aiorch.domain;

/**
 * Represents a boolean answer with reasoning.
 */
public record BooleanAnswer(String reason, boolean answer) {}