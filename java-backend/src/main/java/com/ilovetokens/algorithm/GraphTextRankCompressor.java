package com.ilovetokens.algorithm;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.*;

/**
 * Graph-Based TextRank Compression Algorithm.
 * Models sentences as graph vertices and lexical overlaps as weighted edges.
 * Uses PageRank graph centrality to identify and retain high-signal sentences
 * while pruning redundant or peripheral clauses.
 * Supports manual node overrides, sentence classification, and character offsets for live diffing.
 */
public class GraphTextRankCompressor {

    public static class CompressionGraphResult {
        public String compressedText;
        public JSONArray graphNodes;
        public JSONArray graphEdges;
        public int sentencesKept;
        public int sentencesTotal;
        public List<SentenceSpan> sentenceSpans;

        public CompressionGraphResult(String compressedText, JSONArray graphNodes, JSONArray graphEdges,
                                      int sentencesKept, int sentencesTotal, List<SentenceSpan> sentenceSpans) {
            this.compressedText = compressedText;
            this.graphNodes = graphNodes;
            this.graphEdges = graphEdges;
            this.sentencesKept = sentencesKept;
            this.sentencesTotal = sentencesTotal;
            this.sentenceSpans = sentenceSpans;
        }
    }

    public static class SentenceSpan {
        public int id;
        public String text;
        public double score;
        public boolean kept;
        public String classification; // PRIMARY_INSTRUCTION, KEY_CONTEXT, REDUNDANT

        public SentenceSpan(int id, String text, double score, boolean kept, String classification) {
            this.id = id;
            this.text = text;
            this.score = score;
            this.kept = kept;
            this.classification = classification;
        }
    }

    private static class SentenceNode {
        int index;
        String rawText;
        Set<String> words;
        double pageRankScore = 1.0;
        boolean kept = true;

        public SentenceNode(int index, String rawText) {
            this.index = index;
            this.rawText = rawText.trim();
            this.words = extractKeywords(rawText);
        }
    }

    private static final Set<String> STOPWORDS = Set.of(
            "a", "an", "the", "and", "or", "but", "if", "because", "as", "what",
            "which", "this", "that", "these", "those", "then", "just", "so", "than",
            "such", "both", "through", "about", "for", "is", "of", "while", "during",
            "to", "from", "in", "out", "on", "off", "again", "further", "once",
            "you", "your", "are", "be", "all", "always", "can", "could", "would", "should"
    );

    public CompressionGraphResult compress(String text, String mode) {
        return compress(text, mode, Collections.emptySet(), Collections.emptySet());
    }

    public CompressionGraphResult compress(String text, String mode, Set<Integer> forceKeep, Set<Integer> forcePrune) {
        List<String> rawSentences = splitIntoSentences(text);
        int total = rawSentences.size();

        if (total <= 2) {
            JSONArray nodes = new JSONArray();
            JSONArray edges = new JSONArray();
            List<SentenceSpan> spans = new ArrayList<>();
            for (int i = 0; i < total; i++) {
                JSONObject n = new JSONObject();
                n.put("id", i);
                n.put("label", "S" + (i + 1) + ": " + truncate(rawSentences.get(i), 35));
                n.put("score", 1.0);
                n.put("kept", true);
                n.put("classification", "PRIMARY_INSTRUCTION");
                nodes.put(n);
                spans.add(new SentenceSpan(i, rawSentences.get(i), 1.0, true, "PRIMARY_INSTRUCTION"));
            }
            return new CompressionGraphResult(text, nodes, edges, total, total, spans);
        }

        // 1. Create Graph Vertices
        List<SentenceNode> nodes = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            nodes.add(new SentenceNode(i, rawSentences.get(i)));
        }

        // 2. Build Adjacency Matrix & Edge Weights
        double[][] similarityMatrix = new double[total][total];
        double[] degreeSum = new double[total];
        JSONArray edgesArray = new JSONArray();

        for (int i = 0; i < total; i++) {
            for (int j = i + 1; j < total; j++) {
                double sim = calculateSentenceSimilarity(nodes.get(i).words, nodes.get(j).words);
                if (sim > 0.08) {
                    similarityMatrix[i][j] = sim;
                    similarityMatrix[j][i] = sim;
                    degreeSum[i] += sim;
                    degreeSum[j] += sim;

                    JSONObject edge = new JSONObject();
                    edge.put("from", i);
                    edge.put("to", j);
                    edge.put("weight", Math.round(sim * 100.0) / 100.0);
                    edgesArray.put(edge);
                }
            }
        }

        // 3. Iterative PageRank Centrality Algorithm
        double damping = 0.85;
        int iterations = 25;
        for (int iter = 0; iter < iterations; iter++) {
            double[] nextRank = new double[total];
            for (int i = 0; i < total; i++) {
                double incomingSum = 0.0;
                for (int j = 0; j < total; j++) {
                    if (i != j && similarityMatrix[j][i] > 0 && degreeSum[j] > 0) {
                        incomingSum += (similarityMatrix[j][i] / degreeSum[j]) * nodes.get(j).pageRankScore;
                    }
                }
                nextRank[i] = (1.0 - damping) + damping * incomingSum;
            }
            for (int i = 0; i < total; i++) {
                nodes.get(i).pageRankScore = nextRank[i];
            }
        }

        // 4. Determine Retention Threshold by Mode
        double retentionPct;
        switch (mode.toUpperCase()) {
            case "AGGRESSIVE":
                retentionPct = 0.45; // Keep top 45%
                break;
            case "CONSERVATIVE":
                retentionPct = 0.80; // Keep top 80%
                break;
            case "BALANCED":
            default:
                retentionPct = 0.60; // Keep top 60%
                break;
        }

        int keepCount = Math.max((int) Math.round(total * retentionPct), 1);

        // Sort by PageRank score to identify top central sentences
        List<SentenceNode> sortedByRank = new ArrayList<>(nodes);
        sortedByRank.sort((a, b) -> Double.compare(b.pageRankScore, a.pageRankScore));

        Set<Integer> keptIndices = new HashSet<>();
        for (int i = 0; i < keepCount; i++) {
            SentenceNode n = sortedByRank.get(i);
            n.kept = true;
            keptIndices.add(n.index);
        }
        for (int i = keepCount; i < total; i++) {
            sortedByRank.get(i).kept = false;
        }

        // Apply manual user overrides (if specified)
        if (forceKeep != null) {
            for (Integer idx : forceKeep) {
                if (idx >= 0 && idx < total) {
                    nodes.get(idx).kept = true;
                    keptIndices.add(idx);
                }
            }
        }
        if (forcePrune != null) {
            for (Integer idx : forcePrune) {
                if (idx >= 0 && idx < total) {
                    nodes.get(idx).kept = false;
                    keptIndices.remove(idx);
                }
            }
        }

        // 5. Reconstruct Text & Spans in Original Sequential Order
        StringBuilder compressed = new StringBuilder();
        JSONArray nodesArray = new JSONArray();
        List<SentenceSpan> spans = new ArrayList<>();

        for (SentenceNode node : nodes) {
            String classification = node.pageRankScore > 1.25 ? "PRIMARY_INSTRUCTION" :
                    (node.kept ? "KEY_CONTEXT" : "REDUNDANT");

            JSONObject n = new JSONObject();
            n.put("id", node.index);
            n.put("label", "S" + (node.index + 1) + ": " + truncate(node.rawText, 35));
            n.put("fullText", node.rawText);
            n.put("score", Math.round(node.pageRankScore * 100.0) / 100.0);
            n.put("kept", node.kept);
            n.put("classification", classification);
            nodesArray.put(n);

            spans.add(new SentenceSpan(node.index, node.rawText, Math.round(node.pageRankScore * 100.0) / 100.0, node.kept, classification));

            if (node.kept) {
                if (compressed.length() > 0) compressed.append(" ");
                compressed.append(node.rawText);
            }
        }

        return new CompressionGraphResult(compressed.toString(), nodesArray, edgesArray, keptIndices.size(), total, spans);
    }

    private static double calculateSentenceSimilarity(Set<String> words1, Set<String> words2) {
        if (words1.isEmpty() || words2.isEmpty()) return 0.0;
        Set<String> intersection = new HashSet<>(words1);
        intersection.retainAll(words2);
        if (intersection.isEmpty()) return 0.0;

        double denom = Math.log(words1.size() + 1) + Math.log(words2.size() + 1);
        return denom > 0 ? (intersection.size() / denom) : 0.0;
    }

    private static Set<String> extractKeywords(String sentence) {
        Set<String> keywords = new HashSet<>();
        for (String word : sentence.toLowerCase().split("[^a-zA-Z0-9]+")) {
            if (word.length() > 2 && !STOPWORDS.contains(word)) {
                keywords.add(word);
            }
        }
        return keywords;
    }

    private static List<String> splitIntoSentences(String text) {
        List<String> list = new ArrayList<>();
        String[] parts = text.split("(?<=[.!?])\\s+|(?<=\\n\\n)");
        for (String p : parts) {
            String trimmed = p.trim();
            if (!trimmed.isEmpty()) {
                list.add(trimmed);
            }
        }
        return list;
    }

    private static String truncate(String text, int max) {
        if (text.length() <= max) return text;
        return text.substring(0, max - 3) + "...";
    }
}
