package com.urbansync.service;

import com.urbansync.dto.AiPredictionResult;

public interface PotholeAiGateway {
    AiPredictionResult predict(byte[] imageBytes, String filename, String contentType);
}
