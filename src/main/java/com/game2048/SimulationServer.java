package com.game2048;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Minimal HTTP server for AI simulation. Endpoints:
 *
 *   POST /simulate  body: {"games": N}  →  JSON batch result
 *   GET  /ping                         →  "ok"
 */
public class SimulationServer {

    public static void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/simulate", ex -> {
            if (!"POST".equals(ex.getRequestMethod())) {
                send(ex, 405, "{\"error\":\"use POST\"}");
                return;
            }
            String body = readBody(ex);
            int count = parseCount(body);
            if (count < 1 || count > 100) {
                send(ex, 400, "{\"error\":\"games must be 1-100\"}");
                return;
            }

            SimulationRunner.BatchResult r = SimulationRunner.runBatch(count);

            StringBuilder sb = new StringBuilder();
            sb.append("{");
            sb.append("\"games\":").append(count).append(",");
            sb.append("\"min\":").append(r.min).append(",");
            sb.append("\"max\":").append(r.max).append(",");
            sb.append(String.format("\"avg\":%.1f,", r.avg));
            sb.append(String.format("\"duration_sec\":%.1f,", r.durationSec));
            sb.append("\"results\":[");
            for (int i = 0; i < r.results.size(); i++) {
                SimulationRunner.GameResult g = r.results.get(i);
                sb.append(String.format("{\"score\":%d,\"moves\":%d,\"max_tile\":%d,\"log\":\"%s\"}",
                    g.score, g.moves, g.maxTile, g.logFile != null ? g.logFile : ""));
                if (i < r.results.size() - 1) sb.append(",");
            }
            sb.append("]}");

            send(ex, 200, sb.toString());
        });

        server.createContext("/ping", ex -> send(ex, 200, "ok"));

        server.setExecutor(null); // default executor
        server.start();
        System.out.println("2048 Simulation Server started on http://localhost:" + port);
        System.out.println("  POST /simulate  body: {\"games\": 10}");
        System.out.println("  GET  /ping");
    }

    private static int parseCount(String body) {
        try {
            String s = body.replaceAll("[^0-9]", " ").trim();
            return Integer.parseInt(s.split("\\s+")[0]);
        } catch (Exception e) {
            return -1;
        }
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void send(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
