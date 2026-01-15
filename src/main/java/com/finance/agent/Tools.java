package com.finance.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class Tools {
    private static final Logger logger = LoggerFactory.getLogger(Tools.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build();

    private final String mcpServerUrl;
    private final String contextId;
    private final int timeout;

    public Tools(String mcpServer, String contextId) {
        this.mcpServerUrl = mcpServer.endsWith("/mcp") ? mcpServer : mcpServer + "/mcp";
        this.contextId = contextId != null ? contextId : "default";
        this.timeout = 60;
    }

    public CompletableFuture<List<Map<String, Object>>> getTools() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Create JSON-RPC request for list_tools
                Map<String, Object> request = new HashMap<>();
                request.put("jsonrpc", "2.0");
                request.put("method", "tools/list");
                request.put("id", UUID.randomUUID().toString());
                request.put("params", new HashMap<>());

                String jsonRequest = objectMapper.writeValueAsString(request);
                RequestBody body = RequestBody.create(jsonRequest, MediaType.get("application/json"));
                
                Request httpRequest = new Request.Builder()
                        .url(mcpServerUrl)
                        .post(body)
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Accept", "application/json, text/event-stream")
                        .build();

                try (Response response = httpClient.newCall(httpRequest).execute()) {
                    if (!response.isSuccessful()) {
                        throw new RuntimeException("Failed to connect to MCP server: " + response.code());
                    }

                    String responseBody = response.body().string();
                    
                    // Parse SSE format if present (MCP server returns SSE)
                    String jsonData = responseBody;
                    if (responseBody.contains("event:") || responseBody.contains("data:")) {
                        // Extract JSON from SSE format: "data: {...}"
                        jsonData = extractJsonFromSSE(responseBody);
                    }
                    
                    JsonNode jsonResponse = objectMapper.readTree(jsonData);
                    
                    if (jsonResponse.has("error")) {
                        throw new RuntimeException("MCP server error: " + jsonResponse.get("error"));
                    }

                    JsonNode result = jsonResponse.get("result");
                    if (result == null || !result.has("tools")) {
                        throw new RuntimeException("Invalid MCP response format");
                    }

                    JsonNode tools = result.get("tools");
                    List<Map<String, Object>> toolList = new ArrayList<>();
                    
                    for (JsonNode tool : tools) {
                        Map<String, Object> toolDef = new HashMap<>();
                        toolDef.put("type", "function");
                        
                        Map<String, Object> function = new HashMap<>();
                        function.put("name", tool.get("name").asText());
                        function.put("description", tool.get("description").asText());
                        
                        if (tool.has("inputSchema")) {
                            function.put("parameters", tool.get("inputSchema"));
                        }
                        
                        toolDef.put("function", function);
                        toolList.add(toolDef);
                    }

                    return toolList;
                }
            } catch (IOException e) {
                logger.error("Failed to get tools from MCP server", e);
                throw new RuntimeException("Cannot connect to MCP server: " + e.getMessage(), e);
            }
        });
    }

    public CompletableFuture<Map<String, Object>> callTool(String toolName, Map<String, Object> arguments) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Auto-inject context_id for state isolation
                Map<String, Object> args = new HashMap<>(arguments);
                args.put("context_id", contextId);

                logger.debug("Calling tool '{}' with args: {}", toolName, args.keySet());

                // Create JSON-RPC request for call_tool
                Map<String, Object> request = new HashMap<>();
                request.put("jsonrpc", "2.0");
                request.put("method", "tools/call");
                request.put("id", UUID.randomUUID().toString());
                
                Map<String, Object> params = new HashMap<>();
                params.put("name", toolName);
                params.put("arguments", args);
                request.put("params", params);

                String jsonRequest = objectMapper.writeValueAsString(request);
                RequestBody body = RequestBody.create(jsonRequest, MediaType.get("application/json"));
                
                Request httpRequest = new Request.Builder()
                        .url(mcpServerUrl)
                        .post(body)
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Accept", "application/json, text/event-stream")
                        .build();

                try (Response response = httpClient.newCall(httpRequest).execute()) {
                    if (!response.isSuccessful()) {
                        String errorMsg = "Tool call failed: " + response.code();
                        logger.error(errorMsg);
                        return createErrorResponse(toolName, errorMsg);
                    }

                    String responseBody = response.body().string();
                    
                    // Parse SSE format if present (MCP server returns SSE)
                    String jsonData = responseBody;
                    if (responseBody.contains("event:") || responseBody.contains("data:")) {
                        jsonData = extractJsonFromSSE(responseBody);
                    }
                    
                    JsonNode jsonResponse = objectMapper.readTree(jsonData);
                    
                    if (jsonResponse.has("error")) {
                        String errorMsg = "MCP tool call failed: " + jsonResponse.get("error").toString();
                        logger.error("Tool '{}' failed: {}", toolName, errorMsg);
                        return createErrorResponse(toolName, errorMsg);
                    }

                    JsonNode result = jsonResponse.get("result");
                    if (result == null) {
                        return createErrorResponse(toolName, "No result in MCP response");
                    }

                    // Extract content from result
                    if (result.has("content")) {
                        JsonNode content = result.get("content");
                        if (content.isArray() && content.size() > 0) {
                            JsonNode firstContent = content.get(0);
                            if (firstContent.has("text")) {
                                return objectMapper.convertValue(firstContent.get("text"), Map.class);
                            }
                        }
                    }

                    // Return result as map
                    return objectMapper.convertValue(result, Map.class);
                }
            } catch (IOException e) {
                String errorMsg = "Tool call exception: " + e.getMessage();
                logger.error("Tool '{}' failed: {}", toolName, errorMsg, e);
                return createErrorResponse(toolName, errorMsg);
            }
        });
    }

    private Map<String, Object> createErrorResponse(String toolName, String error) {
        Map<String, Object> response = new HashMap<>();
        response.put("success", false);
        response.put("error", error);
        return response;
    }
    
    /**
     * Extract JSON data from Server-Sent Events (SSE) format.
     * SSE format: "event: message\ndata: {...}"
     */
    private String extractJsonFromSSE(String sseResponse) {
        String[] lines = sseResponse.split("\n");
        for (String line : lines) {
            if (line.startsWith("data: ")) {
                return line.substring(6); // Remove "data: " prefix
            }
        }
        // If no "data:" line found, return original (might be plain JSON)
        return sseResponse;
    }
}
