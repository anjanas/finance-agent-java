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

public class PurpleAgent {
    private static final Logger logger = LoggerFactory.getLogger(PurpleAgent.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build();

    private final String model;
    private final int temperature;
    private final String contextId;
    private final List<Map<String, Object>> conversationHistory;
    private final Tools tools;
    private final String apiKey;
    private final String baseUrl = "https://api.tokenfactory.nebius.com/v1/";

    public PurpleAgent(String model, int temperature, String contextId) {
        this.model = model;
        this.temperature = temperature;
        this.contextId = contextId;
        this.conversationHistory = new ArrayList<>();
        this.tools = new Tools(Config.MCP_SERVER, contextId);
        this.apiKey = Config.NEBIUS_API_KEY;
        if (apiKey == null || apiKey.isEmpty()) {
            throw new IllegalStateException("NEBIUS_API_KEY is required");
        }
    }

    public CompletableFuture<Map<String, Object>> processMessage(
            String message,
            boolean resetConversation) {
        return CompletableFuture.supplyAsync(() -> {
            if (resetConversation) {
                conversationHistory.clear();
            }

            // Add user message to history
            Map<String, Object> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", message);
            conversationHistory.add(userMessage);

            // Get available tools
            List<Map<String, Object>> toolList;
            try {
                toolList = tools.getTools().get();
            } catch (Exception e) {
                logger.error("Failed to get tools", e);
                toolList = Collections.emptyList();
            }

            // Process message with LLM
            for (int iteration = 0; iteration < Config.MAX_ITERATIONS; iteration++) {
                try {
                    // Prepare messages for LLM call
                    List<Map<String, Object>> messages = new ArrayList<>();
                    messages.add(getSystemMessage());
                    messages.addAll(conversationHistory);

                    logger.info("LLM Request [iteration {}]: model={}, temperature={}, context_id={}",
                            iteration + 1, model, temperature, contextId);
                    logger.debug("LLM Request messages: {} messages, last user message: {}",
                            messages.size(),
                            conversationHistory.isEmpty() ? "N/A" :
                                    conversationHistory.get(conversationHistory.size() - 1)
                                            .get("content").toString().substring(0, Math.min(200,
                                                    conversationHistory.get(conversationHistory.size() - 1)
                                                            .get("content").toString().length())));

                    long startTime = System.currentTimeMillis();
                    Map<String, Object> response = callLLM(messages, toolList);
                    long elapsedTime = System.currentTimeMillis() - startTime;

                    String responseContent = (String) response.get("content");
                    int responseLength = responseContent != null ? responseContent.length() : 0;
                    logger.info("LLM Response [iteration {}]: elapsed_time={}ms, response_length={} chars",
                            iteration + 1, elapsedTime, responseLength);
                    logger.debug("LLM Response content: {}",
                            responseContent != null && responseContent.length() > 500 ?
                                    responseContent.substring(0, 500) : responseContent);

                    // Add assistant response to history
                    Map<String, Object> assistantMessage = new HashMap<>();
                    assistantMessage.put("role", "assistant");
                    assistantMessage.put("content", responseContent);
                    conversationHistory.add(assistantMessage);

                    // Process tool calls
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> toolCalls = (List<Map<String, Object>>) response.get("tool_calls");
                    if (toolCalls != null && !toolCalls.isEmpty()) {
                        logger.info("Calling tools {}", toolCalls.size());
                        for (Map<String, Object> toolCall : toolCalls) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> function = (Map<String, Object>) toolCall.get("function");
                            String toolName = (String) function.get("name");
                            Object argumentsObj = function.get("arguments");
                            
                            try {
                                Map<String, Object> toolArgs;
                                if (argumentsObj instanceof String) {
                                    toolArgs = objectMapper.readValue((String) argumentsObj, Map.class);
                                } else {
                                    toolArgs = objectMapper.convertValue(argumentsObj, Map.class);
                                }
                                toolArgs.remove("context_id"); // Remove if present to avoid issues
                                
                                logger.info("Calling tool {} with args {}", toolName, toolArgs.keySet());
                                
                                Map<String, Object> result = tools.callTool(toolName, toolArgs).get();
                                logger.info("Tool {} result {}", toolName, result);

                                // Add tool result to conversation history
                                Map<String, Object> toolMessage = new HashMap<>();
                                toolMessage.put("role", "tool");
                                toolMessage.put("tool_call_id", toolCall.get("id"));
                                toolMessage.put("name", toolName);
                                toolMessage.put("content", objectMapper.writeValueAsString(result));
                                conversationHistory.add(toolMessage);
                            } catch (Exception e) {
                                logger.error("Tool {} failed: {}", toolName, e.getMessage(), e);
                                Map<String, Object> errorResult = new HashMap<>();
                                errorResult.put("success", false);
                                errorResult.put("error", e.getMessage());
                                
                                Map<String, Object> toolMessage = new HashMap<>();
                                toolMessage.put("role", "tool");
                                toolMessage.put("tool_call_id", toolCall.get("id"));
                                toolMessage.put("name", toolName);
                                toolMessage.put("content", objectMapper.writeValueAsString(errorResult));
                                conversationHistory.add(toolMessage);
                            }
                        }
                        // Continue loop to get final answer after tool calls
                        continue;
                    } else {
                        // No tool calls, return final answer
                        Map<String, Object> result = new HashMap<>();
                        result.put("status", "complete");
                        result.put("response", responseContent);
                        return result;
                    }
                } catch (Exception e) {
                    logger.error("Error in iteration {}: {}", iteration + 1, e.getMessage(), e);
                }
            }

            // Max iterations reached
            logger.warn("Max iterations ({}) reached without submitting answer", Config.MAX_ITERATIONS);
            Map<String, Object> result = new HashMap<>();
            result.put("status", "complete");
            result.put("response", "Max iterations reached");
            return result;
        });
    }

    private Map<String, Object> getSystemMessage() {
        Map<String, Object> systemMessage = new HashMap<>();
        systemMessage.put("role", "system");
        systemMessage.put("content", 
                "You are a financial assistant providing faithful information regarding the questions posed by the user.\n" +
                "Use tools to complete your knowledge.");
        return systemMessage;
    }

    private Map<String, Object> callLLM(List<Map<String, Object>> messages, List<Map<String, Object>> tools) {
        try {
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", model);
            requestBody.put("temperature", temperature);
            requestBody.put("messages", messages);
            if (tools != null && !tools.isEmpty()) {
                requestBody.put("tools", tools);
            }

            String jsonRequest = objectMapper.writeValueAsString(requestBody);
            RequestBody body = RequestBody.create(jsonRequest, MediaType.get("application/json"));

            Request request = new Request.Builder()
                    .url(baseUrl + "chat/completions")
                    .post(body)
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .addHeader("Content-Type", "application/json")
                    .build();

            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful()) {
                    String errorBody = response.body() != null ? response.body().string() : "Unknown error";
                    throw new RuntimeException("LLM API call failed: " + response.code() + " - " + errorBody);
                }

                String responseBody = response.body().string();
                JsonNode jsonResponse = objectMapper.readTree(responseBody);

                JsonNode choices = jsonResponse.get("choices");
                if (choices == null || !choices.isArray() || choices.size() == 0) {
                    throw new RuntimeException("No choices in LLM response");
                }

                JsonNode message = choices.get(0).get("message");
                Map<String, Object> result = new HashMap<>();
                result.put("content", message.has("content") ? message.get("content").asText() : null);

                if (message.has("tool_calls")) {
                    List<Map<String, Object>> toolCalls = new ArrayList<>();
                    for (JsonNode toolCall : message.get("tool_calls")) {
                        Map<String, Object> toolCallMap = objectMapper.convertValue(toolCall, Map.class);
                        toolCalls.add(toolCallMap);
                    }
                    result.put("tool_calls", toolCalls);
                }

                // Log token usage if available
                if (jsonResponse.has("usage")) {
                    JsonNode usage = jsonResponse.get("usage");
                    logger.info("LLM Token Usage: prompt_tokens={}, completion_tokens={}, total_tokens={}",
                            usage.has("prompt_tokens") ? usage.get("prompt_tokens").asInt() : "N/A",
                            usage.has("completion_tokens") ? usage.get("completion_tokens").asInt() : "N/A",
                            usage.has("total_tokens") ? usage.get("total_tokens").asInt() : "N/A");
                }

                return result;
            }
        } catch (IOException e) {
            logger.error("LLM API call failed", e);
            throw new RuntimeException("LLM API call failed: " + e.getMessage(), e);
        }
    }

    public List<Map<String, Object>> getConversationHistory() {
        return new ArrayList<>(conversationHistory);
    }
}
