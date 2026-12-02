package com.ilovetokens;

import com.ilovetokens.algorithm.CodeBlockMinifier;
import com.ilovetokens.algorithm.FewShotPruner;
import com.ilovetokens.algorithm.GraphTextRankCompressor;
import com.ilovetokens.algorithm.TrieFillerPruner;
import com.ilovetokens.controller.PromptController;
import com.ilovetokens.repository.DatabaseConnection;
import com.ilovetokens.repository.PromptHistoryRepository;
import com.ilovetokens.service.PromptOptimizerService;
import com.ilovetokens.service.PythonNlpClient;
import com.sun.net.httpserver.HttpServer;

import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class ILoveTokensApplication {

    private static final int PORT = 8080;
    private static final String PYTHON_SERVICE_URL = "http://localhost:5050";

    public static void main(String[] args) {
        System.out.println("============================================================================");
        System.out.println("   ILOVETOKENS : INTELLIGENT PROMPT OPTIMIZER & TOKEN COMPRESSION GATEWAY");
        System.out.println("============================================================================");

        try {
            // 1. Initialize Embedded ACID SQL Database (H2)
            System.out.println("[1/4] Booting Embedded SQL Database & Running Migrations...");
            DatabaseConnection.initializeDatabase();

            // 2. Initialize Core Repositories & Algorithmic Engines
            System.out.println("[2/4] Initializing Trie Pruner, Graph TextRank, Code Minifier & Few-Shot Engines...");
            PromptHistoryRepository historyRepo = new PromptHistoryRepository();
            TrieFillerPruner triePruner = new TrieFillerPruner();
            GraphTextRankCompressor graphCompressor = new GraphTextRankCompressor();
            CodeBlockMinifier codeMinifier = new CodeBlockMinifier();
            FewShotPruner fewShotPruner = new FewShotPruner();
            PythonNlpClient pythonClient = new PythonNlpClient(PYTHON_SERVICE_URL);

            // 3. Initialize Multi-Stage Prompt Pipeline Service
            System.out.println("[3/4] Wiring Multi-Stage Prompt Pipeline & Python Microservice Bridge...");
            PromptOptimizerService optimizerService = new PromptOptimizerService(
                    triePruner, graphCompressor, codeMinifier, fewShotPruner, pythonClient, historyRepo
            );

            // 4. Start HTTP Gateway with Java 23 Virtual Threads
            System.out.println("[4/4] Starting Web Server on Port " + PORT + " with Java Virtual Threads...");
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
            PromptController controller = new PromptController(optimizerService, historyRepo);

            server.createContext("/", controller);
            server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
            server.start();

            System.out.println("----------------------------------------------------------------------------");
            System.out.println("  ✓ ILoveTokens Java 23 Backend Online: http://localhost:" + PORT);
            System.out.println("  ✓ Live Interactive Prompt Studio: http://localhost:" + PORT);
            System.out.println("  ✓ REST API Endpoints: /api/compress, /api/simulate, /api/templates, /api/history, /api/stats");
            System.out.println("  ✓ Python NLP & Tokenizer Target: " + PYTHON_SERVICE_URL);
            System.out.println("----------------------------------------------------------------------------");
            System.out.println("Press Ctrl+C to terminate server gracefully.");

        } catch (Exception e) {
            System.err.println("Fatal startup exception: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
