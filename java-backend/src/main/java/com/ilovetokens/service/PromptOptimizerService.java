package com.ilovetokens.service;

import com.ilovetokens.agent.OptimizationAgent;
import com.ilovetokens.algorithm.CodeBlockMinifier;
import com.ilovetokens.algorithm.FewShotPruner;
import com.ilovetokens.algorithm.GraphTextRankCompressor;
import com.ilovetokens.algorithm.TrieFillerPruner;
import com.ilovetokens.model.CompressionRequest;
import com.ilovetokens.model.CompressionResponse;
import com.ilovetokens.repository.PromptHistoryRepository;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PromptOptimizerService {

    private final TrieFillerPruner triePruner;
    private final GraphTextRankCompressor graphCompressor;
    private final CodeBlockMinifier codeMinifier;
    private final FewShotPruner fewShotPruner;
    private final PythonNlpClient pythonClient;
    private final PromptHistoryRepository historyRepo;
    private final OptimizationAgent optimizationAgent;

    public PromptOptimizerService(TrieFillerPruner triePruner,
                                  GraphTextRankCompressor graphCompressor,
                                  CodeBlockMinifier codeMinifier,
                                  FewShotPruner fewShotPruner,
                                  PythonNlpClient pythonClient,
                                  PromptHistoryRepository historyRepo) {
        this.triePruner = triePruner;
        this.graphCompressor = graphCompressor;
        this.codeMinifier = codeMinifier;
        this.fewShotPruner = fewShotPruner;
        this.pythonClient = pythonClient;
        this.historyRepo = historyRepo;
        this.optimizationAgent = new OptimizationAgent(
                triePruner, graphCompressor, codeMinifier, fewShotPruner, pythonClient
        );
    }

    public CompressionResponse optimizePrompt(CompressionRequest request) {
        if (request.isAgenticMode()) {
            CompressionResponse response = optimizationAgent.execute(request);
            historyRepo.save(response);
            return response;
        }
        String currentText = request.getPrompt();
        List<String> transformations = new ArrayList<>();
        JSONArray graphNodes = new JSONArray();
        JSONArray graphEdges = new JSONArray();
        List<GraphTextRankCompressor.SentenceSpan> sentenceSpans = new ArrayList<>();

        // Stage 1: Code Block AST/Regex Minification (Comments, docstrings, indent condensing)
        if (request.isMinifyCode()) {
            String before = currentText;
            currentText = codeMinifier.minifyCodeBlocks(currentText);
            if (!before.equals(currentText)) {
                transformations.add("Code Minifier stripped non-functional comments, docstrings, and blank lines from code blocks");
            }
        }

        // Stage 2: Few-Shot Exemplar Pruning (Retains top 2 exemplars, prunes redundant patterns)
        if (request.isPruneFewShot()) {
            String before = currentText;
            currentText = fewShotPruner.prune(currentText, 2);
            if (!before.equals(currentText)) {
                transformations.add("Few-Shot Pruner capped repetitive examples to the top 2 highest-signal exemplars");
            }
        }

        // Stage 3: Trie Conversational Fluff & Politeness Removal
        if (request.isRemoveFluff()) {
            String before = currentText;
            currentText = triePruner.prune(currentText);
            if (!before.equals(currentText)) {
                transformations.add("Trie pattern matching pruned conversational preambles, greetings, and polite boilerplate");
            }
        }

        // Stage 4: Whitespace and Structural Formatting Minification
        if (request.isMinifyWhitespace()) {
            String before = currentText;
            currentText = currentText.replaceAll("[ \\t]+", " ")
                                     .replaceAll("\\n{3,}", "\n\n")
                                     .trim();
            if (!before.equals(currentText)) {
                transformations.add("Minified redundant whitespace and condensed consecutive line breaks");
            }
        }

        // Stage 5: Graph TextRank Sentence Centrality Compression
        if (request.isEnableGraphCentrality()) {
            GraphTextRankCompressor.CompressionGraphResult graphRes = graphCompressor.compress(
                    currentText,
                    request.getMode(),
                    request.getForceKeepNodes(),
                    request.getForcePruneNodes()
            );
            currentText = graphRes.compressedText;
            graphNodes = graphRes.graphNodes;
            graphEdges = graphRes.graphEdges;
            sentenceSpans = graphRes.sentenceSpans;

            if (graphRes.sentencesTotal > graphRes.sentencesKept) {
                int pruned = graphRes.sentencesTotal - graphRes.sentencesKept;
                transformations.add("Graph TextRank algorithm pruned " + pruned + " peripheral clauses (retained " + graphRes.sentencesKept + "/" + graphRes.sentencesTotal + " core nodes)");
            }
        }

        // Stage 6: Python NLP Analysis (Token Counts, BPE Estimation, Multi-Model Pricing & Semantic Retention)
        PythonNlpClient.NlpAnalysisResult analysis = pythonClient.analyze(request.getPrompt(), currentText);

        String jobId = "JOB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        CompressionResponse response = new CompressionResponse(
                jobId,
                request.getTitle(),
                request.getMode(),
                request.getPrompt(),
                currentText,
                analysis.originalTokens,
                analysis.compressedTokens,
                analysis.tokensSaved,
                analysis.compressionRatio,
                analysis.semanticScore,
                analysis.costSavedUsd,
                analysis.latencySavedMs,
                graphNodes,
                graphEdges,
                transformations,
                sentenceSpans,
                analysis.pricingComparison
        );

        // Stage 7: Record to ACID SQL Ledger (H2)
        historyRepo.save(response);

        return response;
    }

    public JSONObject simulateAiOutput(String original, String compressed, String model) {
        return pythonClient.simulate(original, compressed, model);
    }
}
