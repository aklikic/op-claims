package com.example.aiorch.domain;

/**
 * Represents a string answer with reasoning.
 */
public record StringAnswer(String reason, String answer) {}