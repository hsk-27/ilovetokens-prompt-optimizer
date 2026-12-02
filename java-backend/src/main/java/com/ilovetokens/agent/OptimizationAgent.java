package com.ilovetokens.agent;

import com.ilovetokens.algorithm.CodeBlockMinifier;
import com.ilovetokens.algorithm.FewShotPruner;
import com.ilovetokens.algorithm.GraphTextRankCompressor;
import com.ilovetokens.algorithm.TrieFillerPruner;
import com.ilovetokens.model.CompressionRequest;
import com.ilovetokens.model.CompressionResponse;
import com.ilovetokens.service.PythonNlpClient;
import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Bounded Plan -> Act -> Observe -> Reflect prompt optimization agent.
 * Coordinates deterministic compression tools with semantic-retention SLA
 * self-correction and optional generative distillation guarded by verification.
 */
public class OptimizationAgent {

    private final TrieFillerPruner triePruner;
    private final GraphTextRankCompressor graphCompressor;
    private final CodeBlockMinifier codeMinifier;
    private final FewShotPruner fewShotPruner;
    private final PythonNlpClient pythonClient;

    public OptimizationAgent(TrieFillerPruner triePruner,
                             GraphTextRankCompressor graphCompressor,
                             CodeBlockMinifier codeMinifier,
                             FewShotPruner fewShotPruner,
                             PythonNlpClient pythonClient) {
        this.triePruner = triePruner;
        this.graphCompressor = graphCompressor;
        this.codeMinifier = codeMinifier;
        this.fewShotPruner = fewShotPruner;
        this.pythonClient = pythonClient;
    }

    public CompressionResponse execute(CompressionRequest request) {
        String original = request.getPrompt();
        List<String> transformations = new ArrayList<>();
        JSONArray agentTrace = new JSONArray();
        int stepCounter = 1;
        int iterations = 1;

        // 1. PLAN: Inspect prompt structure and select strategy + semantic retention SLA
        boolean hasCode = original.contains("```");
        boolean hasFewShot = original.contains("Input:") || original.contains("Example 1");
        boolean hasRagChunks = original.contains("CHUNK") || original.contains("---");

        String strategy = hasCode ? "CODE_AUDIT_PIPELINE"
                : hasFewShot ? "FEW_SHOT_DISTILLATION"
                : hasRagChunks ? "RAG_CONTEXT_COMPRESSION"
                : "DIRECTIVE_COMPRESSION";

        double targetRetention = resolveTargetRetention(request.getMode());
        agentTrace.put(traceStep(stepCounter++, "PLAN", "strategy_planner",
                "Selected " + strategy + " for mode " + request.getMode() +
                        " (semantic SLA >= " + Math.round(targetRetention * 100) + "%)",
                0, 1.0));

        // 2. ACT: Execute deterministic tool pipeline
        String deterministicBase = applyDeterministicPrepasses(request, transformations, agentTrace, stepCounter);
        stepCounter = agentTrace.length() + 1;

        String activeMode = request.getMode();
        GraphTextRankCompressor.CompressionGraphResult graphRes = null;
        String candidateText = deterministicBase;

        if (request.isEnableGraphCentrality()) {
            graphRes = graphCompressor.compress(
                    deterministicBase, activeMode, request.getForceKeepNodes(), request.getForcePruneNodes()
            );
            candidateText = graphRes.compressedText;
            if (graphRes.sentencesTotal > graphRes.sentencesKept) {
                int pruned = graphRes.sentencesTotal - graphRes.sentencesKept;
                String msg = "Graph TextRank (" + activeMode + ") pruned " + pruned +
                        " peripheral clauses (" + graphRes.sentencesKept + "/" + graphRes.sentencesTotal + " kept)";
                transformations.add(msg);
                agentTrace.put(traceStep(stepCounter++, "ACT", "textrank_graph", msg, 0, 1.0));
            }
        }

        // 3. OBSERVE: Evaluate token reduction and semantic retention
        PythonNlpClient.NlpAnalysisResult analysis = pythonClient.analyze(original, candidateText);
        agentTrace.put(traceStep(stepCounter++, "OBSERVE", "semantic_evaluator",
                "Evaluated draft: " + analysis.compressedTokens + " tokens, semantic retention " +
                        Math.round(analysis.semanticScore * 1000.0) / 10.0 + "%",
                analysis.compressedTokens, analysis.semanticScore));

        // 4. REFLECT (Self-Correction): Relax aggressiveness if semantic retention fell below SLA
        if (request.isEnableGraphCentrality() && analysis.semanticScore < targetRetention && !"CONSERVATIVE".equals(activeMode)) {
            String fallbackMode = "AGGRESSIVE".equals(activeMode) ? "BALANCED" : "CONSERVATIVE";
            iterations++;
            agentTrace.put(traceStep(stepCounter++, "REFLECT", "sla_critic",
                    "Semantic retention (" + Math.round(analysis.semanticScore * 1000.0) / 10.0 +
                            "%) below SLA (" + Math.round(targetRetention * 100) + "%); relaxing mode " +
                            activeMode + " -> " + fallbackMode,
                    analysis.compressedTokens, analysis.semanticScore));

            GraphTextRankCompressor.CompressionGraphResult retryGraph = graphCompressor.compress(
                    deterministicBase, fallbackMode, request.getForceKeepNodes(), request.getForcePruneNodes()
            );
            PythonNlpClient.NlpAnalysisResult retryAnalysis = pythonClient.analyze(original, retryGraph.compressedText);

            if (retryAnalysis.semanticScore >= analysis.semanticScore) {
                graphRes = retryGraph;
                candidateText = retryGraph.compressedText;
                analysis = retryAnalysis;
                activeMode = fallbackMode;
                transformations.add("Agent self-correction relaxed TextRank to " + fallbackMode + " to preserve semantic SLA");
                agentTrace.put(traceStep(stepCounter++, "OBSERVE", "semantic_evaluator",
                        "Post-correction draft: " + analysis.compressedTokens + " tokens, semantic retention " +
                                Math.round(analysis.semanticScore * 1000.0) / 10.0 + "%",
                        analysis.compressedTokens, analysis.semanticScore));
            }
        }

        // 5. REFLECT + ACT (Generative Refinement Tool with Verification Guardrail)
        if (request.isEnableGenerativeRefine()) {
            PythonNlpClient.RefineResult refined = pythonClient.refine(original, candidateText, activeMode);
            if (refined.refinedPrompt != null && !refined.refinedPrompt.isBlank() && !refined.refinedPrompt.equals(candidateText)) {
                boolean codePreserved = !hasCode || refined.refinedPrompt.contains("```");
                PythonNlpClient.NlpAnalysisResult refinedAnalysis = pythonClient.analyze(original, refined.refinedPrompt);

                boolean keepsQuality = refinedAnalysis.semanticScore >= Math.min(targetRetention, analysis.semanticScore - 0.02);
                boolean reducesOrMatchesTokens = refinedAnalysis.compressedTokens <= analysis.compressedTokens;

                if (codePreserved && keepsQuality && reducesOrMatchesTokens) {
                    iterations++;
                    candidateText = refined.refinedPrompt;
                    analysis = refinedAnalysis;
                    String msg = "Generative Refiner (" + refined.provider + "): " + refined.rationale;
                    transformations.add(msg);
                    agentTrace.put(traceStep(stepCounter++, "ACT", "generative_refine",
                            msg + " -> " + analysis.compressedTokens + " tokens",
                            analysis.compressedTokens, analysis.semanticScore));
                } else {
                    agentTrace.put(traceStep(stepCounter++, "REFLECT", "guardrail_verifier",
                            "Rejected generative rewrite (codePreserved=" + codePreserved +
                                    ", retention=" + Math.round(refinedAnalysis.semanticScore * 1000.0) / 10.0 +
                                    "%); retained verified deterministic draft",
                            analysis.compressedTokens, analysis.semanticScore));
                }
            } else {
                agentTrace.put(traceStep(stepCounter++, "REFLECT", "generative_refine",
                        "Skipped generative rewrite (" + refined.rationale + ")",
                        analysis.compressedTokens, analysis.semanticScore));
            }
        }

        JSONArray graphNodes = graphRes != null ? graphRes.graphNodes : new JSONArray();
        JSONArray graphEdges = graphRes != null ? graphRes.graphEdges : new JSONArray();
        List<GraphTextRankCompressor.SentenceSpan> spans = graphRes != null ? graphRes.sentenceSpans : new ArrayList<>();
        String jobId = "JOB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        return new CompressionResponse(
                jobId,
                request.getTitle(),
                activeMode,
                original,
                candidateText,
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
                spans,
                analysis.pricingComparison,
                strategy,
                iterations,
                agentTrace
        );
    }

    private String applyDeterministicPrepasses(CompressionRequest request,
                                               List<String> transformations,
                                               JSONArray agentTrace,
                                               int startStep) {
        String currentText = request.getPrompt();
        int step = startStep;

        if (request.isMinifyCode()) {
            String before = currentText;
            currentText = codeMinifier.minifyCodeBlocks(currentText);
            if (!before.equals(currentText)) {
                String msg = "Code Minifier stripped non-functional comments, docstrings, and blank lines from code blocks";
                transformations.add(msg);
                agentTrace.put(traceStep(step++, "ACT", "code_minifier", msg, 0, 1.0));
            }
        }

        if (request.isPruneFewShot()) {
            String before = currentText;
            currentText = fewShotPruner.prune(currentText, 2);
            if (!before.equals(currentText)) {
                String msg = "Few-Shot Pruner capped repetitive examples to the top 2 highest-signal exemplars";
                transformations.add(msg);
                agentTrace.put(traceStep(step++, "ACT", "few_shot_pruner", msg, 0, 1.0));
            }
        }

        if (request.isRemoveFluff()) {
            String before = currentText;
            currentText = triePruner.prune(currentText);
            if (!before.equals(currentText)) {
                String msg = "Trie pattern matching pruned conversational preambles, greetings, and polite boilerplate";
                transformations.add(msg);
                agentTrace.put(traceStep(step++, "ACT", "trie_filler_pruner", msg, 0, 1.0));
            }
        }

        if (request.isMinifyWhitespace()) {
            String before = currentText;
            currentText = currentText.replaceAll("[ \\t]+", " ")
                    .replaceAll("\\n{3,}", "\n\n")
                    .trim();
            if (!before.equals(currentText)) {
                String msg = "Minified redundant whitespace and condensed consecutive line breaks";
                transformations.add(msg);
                agentTrace.put(traceStep(step++, "ACT", "whitespace_condenser", msg, 0, 1.0));
            }
        }

        return currentText;
    }

    private double resolveTargetRetention(String mode) {
        if ("CONSERVATIVE".equalsIgnoreCase(mode)) return 0.84;
        if ("AGGRESSIVE".equalsIgnoreCase(mode)) return 0.65;
        return 0.76;
    }

    private JSONObject traceStep(int step, String phase, String tool, String detail, int tokens, double semanticScore) {
        JSONObject obj = new JSONObject();
        obj.put("step", step);
        obj.put("phase", phase);
        obj.put("tool", tool);
        obj.put("detail", detail);
        if (tokens > 0) {
            obj.put("tokens", tokens);
            obj.put("semanticScore", semanticScore);
        }
        return obj;
    }
}
