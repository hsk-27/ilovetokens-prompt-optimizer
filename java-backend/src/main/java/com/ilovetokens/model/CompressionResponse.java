package com.ilovetokens.model;

import com.ilovetokens.algorithm.GraphTextRankCompressor.SentenceSpan;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class CompressionResponse {
    private String jobId;
    private String title;
    private String mode;
    private String originalPrompt;
    private String compressedPrompt;
    private int originalTokens;
    private int compressedTokens;
    private int tokensSaved;
    private double compressionRatio;
    private double semanticScore;
    private double costSavedUsd;
    private int latencySavedMs;
    private JSONArray graphNodes;
    private JSONArray graphEdges;
    private List<String> transformationsApplied;
    private List<SentenceSpan> sentenceSpans;
    private JSONObject pricingComparison;
    private String strategy;
    private int agentIterations;
    private JSONArray agentTrace;

    public CompressionResponse(String jobId, String title, String mode, String originalPrompt, String compressedPrompt,
                               int originalTokens, int compressedTokens, int tokensSaved, double compressionRatio,
                               double semanticScore, double costSavedUsd, int latencySavedMs,
                               JSONArray graphNodes, JSONArray graphEdges, List<String> transformationsApplied,
                               List<SentenceSpan> sentenceSpans, JSONObject pricingComparison) {
        this(jobId, title, mode, originalPrompt, compressedPrompt, originalTokens, compressedTokens,
                tokensSaved, compressionRatio, semanticScore, costSavedUsd, latencySavedMs,
                graphNodes, graphEdges, transformationsApplied, sentenceSpans, pricingComparison,
                "STANDARD_PIPELINE", 1, new JSONArray());
    }

    public CompressionResponse(String jobId, String title, String mode, String originalPrompt, String compressedPrompt,
                               int originalTokens, int compressedTokens, int tokensSaved, double compressionRatio,
                               double semanticScore, double costSavedUsd, int latencySavedMs,
                               JSONArray graphNodes, JSONArray graphEdges, List<String> transformationsApplied,
                               List<SentenceSpan> sentenceSpans, JSONObject pricingComparison,
                               String strategy, int agentIterations, JSONArray agentTrace) {
        this.jobId = jobId;
        this.title = title;
        this.mode = mode;
        this.originalPrompt = originalPrompt;
        this.compressedPrompt = compressedPrompt;
        this.originalTokens = originalTokens;
        this.compressedTokens = compressedTokens;
        this.tokensSaved = tokensSaved;
        this.compressionRatio = compressionRatio;
        this.semanticScore = semanticScore;
        this.costSavedUsd = costSavedUsd;
        this.latencySavedMs = latencySavedMs;
        this.graphNodes = graphNodes != null ? graphNodes : new JSONArray();
        this.graphEdges = graphEdges != null ? graphEdges : new JSONArray();
        this.transformationsApplied = transformationsApplied != null ? transformationsApplied : new ArrayList<>();
        this.sentenceSpans = sentenceSpans != null ? sentenceSpans : new ArrayList<>();
        this.pricingComparison = pricingComparison != null ? pricingComparison : new JSONObject();
        this.strategy = strategy != null ? strategy : "STANDARD_PIPELINE";
        this.agentIterations = Math.max(agentIterations, 1);
        this.agentTrace = agentTrace != null ? agentTrace : new JSONArray();
    }

    public String getJobId() { return jobId; }
    public String getTitle() { return title; }
    public String getMode() { return mode; }
    public String getOriginalPrompt() { return originalPrompt; }
    public String getCompressedPrompt() { return compressedPrompt; }
    public int getOriginalTokens() { return originalTokens; }
    public int getCompressedTokens() { return compressedTokens; }
    public int getTokensSaved() { return tokensSaved; }
    public double getCompressionRatio() { return compressionRatio; }
    public double getSemanticScore() { return semanticScore; }
    public double getCostSavedUsd() { return costSavedUsd; }
    public int getLatencySavedMs() { return latencySavedMs; }
    public JSONArray getGraphNodes() { return graphNodes; }
    public JSONArray getGraphEdges() { return graphEdges; }
    public List<String> getTransformationsApplied() { return transformationsApplied; }
    public List<SentenceSpan> getSentenceSpans() { return sentenceSpans; }
    public JSONObject getPricingComparison() { return pricingComparison; }
    public String getStrategy() { return strategy; }
    public int getAgentIterations() { return agentIterations; }
    public JSONArray getAgentTrace() { return agentTrace; }
}
