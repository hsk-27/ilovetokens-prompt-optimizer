package com.ilovetokens.controller;

import com.ilovetokens.algorithm.GraphTextRankCompressor;
import com.ilovetokens.model.CompressionRequest;
import com.ilovetokens.model.CompressionResponse;
import com.ilovetokens.model.SavedPromptRecord;
import com.ilovetokens.repository.PromptHistoryRepository;
import com.ilovetokens.service.PromptOptimizerService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PromptController implements HttpHandler {

    private final PromptOptimizerService optimizerService;
    private final PromptHistoryRepository historyRepo;

    public PromptController(PromptOptimizerService optimizerService, PromptHistoryRepository historyRepo) {
        this.optimizerService = optimizerService;
        this.historyRepo = historyRepo;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        try {
            if ("/api/status".equals(path) && "GET".equalsIgnoreCase(method)) {
                handleStatus(exchange);
            } else if ("/api/templates".equals(path) && "GET".equalsIgnoreCase(method)) {
                handleGetTemplates(exchange);
            } else if ("/api/history".equals(path) && "GET".equalsIgnoreCase(method)) {
                handleGetHistory(exchange);
            } else if ("/api/stats".equals(path) && "GET".equalsIgnoreCase(method)) {
                handleGetStats(exchange);
            } else if ("/api/compress".equals(path) && "POST".equalsIgnoreCase(method)) {
                handleCompress(exchange);
            } else if ("/api/simulate".equals(path) && "POST".equalsIgnoreCase(method)) {
                handleSimulate(exchange);
            } else if (path.equals("/") || path.startsWith("/dashboard") || path.endsWith(".html") || path.endsWith(".js") || path.endsWith(".css")) {
                handleStaticFile(exchange, path);
            } else {
                sendJsonResponse(exchange, 404, new JSONObject().put("error", "Not Found: " + path));
            }
        } catch (Exception e) {
            e.printStackTrace();
            sendJsonResponse(exchange, 500, new JSONObject().put("error", e.getMessage()));
        }
    }

    private void handleStatus(HttpExchange exchange) throws IOException {
        JSONObject res = new JSONObject();
        String geminiKey = System.getenv("GEMINI_API_KEY");
        boolean liveLlm = geminiKey != null && !geminiKey.isBlank();
        res.put("status", "ACTIVE");
        res.put("engine", "ILoveTokens Prompt Compression Engine");
        res.put("javaVersion", System.getProperty("java.version"));
        res.put("virtualThreads", true);
        res.put("agenticLoop", true);
        res.put("llmProvider", liveLlm ? "GEMINI_API" : "LOCAL_AGENTIC");
        sendJsonResponse(exchange, 200, res);
    }

    private void handleGetTemplates(HttpExchange exchange) throws IOException {
        JSONArray templates = historyRepo.getTemplates();
        sendJsonResponse(exchange, 200, new JSONObject().put("templates", templates));
    }

    private void handleGetHistory(HttpExchange exchange) throws IOException {
        List<SavedPromptRecord> records = historyRepo.findRecent(25);
        JSONArray arr = new JSONArray();
        for (SavedPromptRecord r : records) {
            JSONObject obj = new JSONObject();
            obj.put("jobId", r.getJobId());
            obj.put("title", r.getTitle());
            obj.put("mode", r.getMode());
            obj.put("originalTokens", r.getOriginalTokens());
            obj.put("compressedTokens", r.getCompressedTokens());
            obj.put("tokensSaved", r.getTokensSaved());
            obj.put("compressionRatio", r.getCompressionRatio());
            obj.put("semanticScore", r.getSemanticScore());
            obj.put("costSavedUsd", r.getCostSavedUsd());
            obj.put("latencySavedMs", r.getLatencySavedMs());
            obj.put("createdAt", r.getCreatedAt().toString());
            arr.put(obj);
        }
        sendJsonResponse(exchange, 200, new JSONObject().put("history", arr));
    }

    private void handleGetStats(HttpExchange exchange) throws IOException {
        JSONObject stats = historyRepo.getCumulativeStats();
        sendJsonResponse(exchange, 200, stats);
    }

    private void handleCompress(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        JSONObject req = new JSONObject(body);

        String title = req.optString("title", "Custom Prompt");
        String prompt = req.getString("prompt");
        String mode = req.optString("mode", "BALANCED");
        boolean removeFluff = req.optBoolean("removeFluff", true);
        boolean enableGraphCentrality = req.optBoolean("enableGraphCentrality", true);
        boolean minifyWhitespace = req.optBoolean("minifyWhitespace", true);
        boolean minifyCode = req.optBoolean("minifyCode", true);
        boolean pruneFewShot = req.optBoolean("pruneFewShot", true);
        boolean agenticMode = req.optBoolean("agenticMode", true);
        boolean enableGenerativeRefine = req.optBoolean("enableGenerativeRefine", true);

        Set<Integer> forceKeepNodes = new HashSet<>();
        if (req.has("forceKeepNodes")) {
            JSONArray arr = req.getJSONArray("forceKeepNodes");
            for (int i = 0; i < arr.length(); i++) {
                forceKeepNodes.add(arr.getInt(i));
            }
        }

        Set<Integer> forcePruneNodes = new HashSet<>();
        if (req.has("forcePruneNodes")) {
            JSONArray arr = req.getJSONArray("forcePruneNodes");
            for (int i = 0; i < arr.length(); i++) {
                forcePruneNodes.add(arr.getInt(i));
            }
        }

        CompressionRequest compReq = new CompressionRequest(
                title, prompt, mode, removeFluff, enableGraphCentrality,
                minifyWhitespace, minifyCode, pruneFewShot,
                agenticMode, enableGenerativeRefine,
                forceKeepNodes, forcePruneNodes
        );

        CompressionResponse result = optimizerService.optimizePrompt(compReq);

        JSONObject res = new JSONObject();
        res.put("jobId", result.getJobId());
        res.put("title", result.getTitle());
        res.put("mode", result.getMode());
        res.put("originalPrompt", result.getOriginalPrompt());
        res.put("compressedPrompt", result.getCompressedPrompt());
        res.put("originalTokens", result.getOriginalTokens());
        res.put("compressedTokens", result.getCompressedTokens());
        res.put("tokensSaved", result.getTokensSaved());
        res.put("compressionRatio", result.getCompressionRatio());
        res.put("semanticScore", result.getSemanticScore());
        res.put("costSavedUsd", result.getCostSavedUsd());
        res.put("latencySavedMs", result.getLatencySavedMs());
        res.put("graphNodes", result.getGraphNodes());
        res.put("graphEdges", result.getGraphEdges());
        res.put("transformations", new JSONArray(result.getTransformationsApplied()));

        // Sentence spans for visual diffing
        JSONArray spansArr = new JSONArray();
        for (GraphTextRankCompressor.SentenceSpan s : result.getSentenceSpans()) {
            JSONObject spanObj = new JSONObject();
            spanObj.put("id", s.id);
            spanObj.put("text", s.text);
            spanObj.put("score", s.score);
            spanObj.put("kept", s.kept);
            spanObj.put("classification", s.classification);
            spansArr.put(spanObj);
        }
        res.put("sentenceSpans", spansArr);
        res.put("pricingComparison", result.getPricingComparison());
        res.put("strategy", result.getStrategy());
        res.put("agentIterations", result.getAgentIterations());
        res.put("agentTrace", result.getAgentTrace());

        sendJsonResponse(exchange, 200, res);
    }

    private void handleSimulate(HttpExchange exchange) throws IOException {
        InputStream is = exchange.getRequestBody();
        String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        JSONObject req = new JSONObject(body);

        String original = req.optString("originalPrompt", "");
        String compressed = req.optString("compressedPrompt", "");
        String model = req.optString("model", "gpt-4o");

        JSONObject simulation = optimizerService.simulateAiOutput(original, compressed, model);
        sendJsonResponse(exchange, 200, simulation);
    }

    private void handleStaticFile(HttpExchange exchange, String requestPath) throws IOException {
        String target = requestPath.equals("/") ? "dashboard/index.html" : requestPath.replaceFirst("^/", "");
        if (target.startsWith("dashboard/") && !target.endsWith(".html") && !target.endsWith(".css") && !target.endsWith(".js")) {
            target = "dashboard/index.html";
        }

        String[] searchPaths = {"../../" + target, "../" + target, target, "dashboard/index.html"};
        Path foundPath = null;
        for (String p : searchPaths) {
            Path path = Paths.get(p);
            if (Files.exists(path) && !Files.isDirectory(path)) {
                foundPath = path;
                break;
            }
        }

        if (foundPath != null) {
            byte[] bytes = Files.readAllBytes(foundPath);
            String contentType = "text/html; charset=UTF-8";
            if (foundPath.toString().endsWith(".css")) contentType = "text/css";
            else if (foundPath.toString().endsWith(".js")) contentType = "application/javascript";
            else if (foundPath.toString().endsWith(".json")) contentType = "application/json";

            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        } else {
            sendJsonResponse(exchange, 404, new JSONObject().put("error", "File not found: " + target));
        }
    }

    private void sendJsonResponse(HttpExchange exchange, int status, JSONObject json) throws IOException {
        byte[] bytes = json.toString(2).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
