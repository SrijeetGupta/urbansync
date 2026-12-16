package com.urbansync.dto;

public record AiPredictionResult(
        Integer score,
        String level,
        Integer count
) {}
