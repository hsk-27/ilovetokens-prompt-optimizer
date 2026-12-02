package com.ilovetokens.model;

import java.time.LocalDateTime;

public class SavedPromptRecord {
    private String jobId;
    private String title;
    private String mode;
    private int originalTokens;
    private int compressedTokens;
    private int tokensSaved;
    private double compressionRatio;
    private double semanticScore;
    private double costSavedUsd;
    private int latencySavedMs;
    private LocalDateTime createdAt;

    public SavedPromptRecord(String jobId, String title, String mode, int originalTokens, int compressedTokens,
                             int tokensSaved, double compressionRatio, double semanticScore,
                             double costSavedUsd, int latencySavedMs, LocalDateTime createdAt) {
        this.jobId = jobId;
        this.title = title;
        this.mode = mode;
        this.originalTokens = originalTokens;
        this.compressedTokens = compressedTokens;
        this.tokensSaved = tokensSaved;
        this.compressionRatio = compressionRatio;
        this.semanticScore = semanticScore;
        this.costSavedUsd = costSavedUsd;
        this.latencySavedMs = latencySavedMs;
        this.createdAt = createdAt;
    }

    public String getJobId() { return jobId; }
    public String getTitle() { return title; }
    public String getMode() { return mode; }
    public int getOriginalTokens() { return originalTokens; }
    public int getCompressedTokens() { return compressedTokens; }
    public int getTokensSaved() { return tokensSaved; }
    public double getCompressionRatio() { return compressionRatio; }
    public double getSemanticScore() { return semanticScore; }
    public double getCostSavedUsd() { return costSavedUsd; }
    public int getLatencySavedMs() { return latencySavedMs; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
