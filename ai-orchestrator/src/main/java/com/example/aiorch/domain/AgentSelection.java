package com.example.aiorch.domain;

import java.util.List;

/**
 * Result of agent selection containing the list of agent IDs to be used for processing
 */
public record AgentSelection(List<String> agents) {}