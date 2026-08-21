package com.graphapp.dto;

/**
 * Direction of a quality metric: whether a lower or higher value is better,
 * or whether the value is purely descriptive (no good/bad ranking).
 */
public enum BetterIs {
    LOWER,
    HIGHER,
    DESCRIPTIVE
}