package com.finance.agent;

import com.finance.agent.a2a.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;

@SpringBootApplication
@RestController
public class Server {
    private static final Logger logger = LoggerFactory.getLogger(Server.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();

    private final AgentExecutor executor;
    private final AgentCard agentCard;

    public Server() {
        this.executor = new AgentExecutor(Config.MODEL_NAME, 0);
        String cardUrl = System.getProperty("card.url", 
                "http://127.0.0.1:" + System.getProperty("server.port", "9019") + "/");
        this.agentCard = AgentCardFactory.createAgentCard(cardUrl);
    }

    public static void main(String[] args) {
        // Parse command line arguments
        String host = "127.0.0.1";
        int port = 9019;
        String cardUrl = null;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--host":
                    if (i + 1 < args.length) host = args[++i];
                    break;
                case "--port":
                    if (i + 1 < args.length) port = Integer.parseInt(args[++i]);
                    break;
                case "--card-url":
                    if (i + 1 < args.length) cardUrl = args[++i];
                    break;
            }
        }

        System.setProperty("server.address", host);
        System.setProperty("server.port", String.valueOf(port));
        if (cardUrl != null) {
            System.setProperty("card.url", cardUrl);
        }

        logger.info("Starting Finance Purple Agent on {}:{}", host, port);
        logger.info("Agent card available at: http://{}:{}/card", host, port);

        SpringApplication.run(Server.class, args);
    }

    @GetMapping("/card")
    public ResponseEntity<AgentCard> getAgentCard() {
        return ResponseEntity.ok(agentCard);
    }

    @GetMapping("/.well-known/agent-card.json")
    public ResponseEntity<AgentCard> getWellKnownAgentCard() {
        return ResponseEntity.ok(agentCard);
    }

    @PostMapping("/")
    public ResponseEntity<?> handleJsonRpc(@RequestBody JsonRpcRequest request) {
        try {
            String method = request.getMethod();
            Object id = request.getId();

            JsonRpcResponse response = new JsonRpcResponse();
            response.setId(id);

            switch (method) {
                case "message/send":
                    response.setResult(handleMessageSend(request.getParams()));
                    break;
                case "tasks/get":
                    response.setResult(handleTasksGet(request.getParams()));
                    break;
                case "tasks/cancel":
                    response.setResult(handleTasksCancel(request.getParams()));
                    break;
                default:
                    JsonRpcError error = new JsonRpcError(-32601, "Method not found: " + method);
                    response.setError(error);
            }

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            logger.error("Error handling JSON-RPC request", e);
            JsonRpcResponse errorResponse = new JsonRpcResponse();
            errorResponse.setId(request.getId());
            errorResponse.setError(new JsonRpcError(-32603, "Internal error: " + e.getMessage()));
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> handleMessageSend(Object params) {
        try {
            Map<String, Object> paramsMap = objectMapper.convertValue(params, Map.class);
            Map<String, Object> messageMap = (Map<String, Object>) paramsMap.get("message");
            
            if (messageMap == null) {
                throw new RuntimeException("Missing 'message' in params");
            }
            
            // Use readValue instead of convertValue for better error handling
            String messageJson = objectMapper.writeValueAsString(messageMap);
            Message message = objectMapper.readValue(messageJson, Message.class);
            String messageId = message.getMessageId() != null ? message.getMessageId() : 
                    UUID.randomUUID().toString();
            String contextId = message.getContextId() != null ? message.getContextId() : 
                    UUID.randomUUID().toString();
            String taskId = message.getTaskId() != null ? message.getTaskId() : 
                    UUID.randomUUID().toString();

            // Set IDs if not present
            if (message.getMessageId() == null) {
                message.setMessageId(messageId);
            }
            if (message.getContextId() == null) {
                message.setContextId(contextId);
            }
            if (message.getTaskId() == null) {
                message.setTaskId(taskId);
            }

            Task task = executor.execute(message, taskId, contextId).get();

            // Get agent result
            Map<String, Object> agentResult = task.getAgentResult();
            if (agentResult == null) {
                logger.warn("Agent result is null for task {}", taskId);
                agentResult = new HashMap<>();
                agentResult.put("status", "complete");
                agentResult.put("response", "No response generated");
            }
            String responseText = agentResult.containsKey("response") ? 
                    (String) agentResult.get("response") : 
                    (agentResult.containsKey("status") ? (String) agentResult.get("status") : "Response completed");

            // Create response message
            Message responseMessage = new Message();
            responseMessage.setMessageId(UUID.randomUUID().toString());
            responseMessage.setRole("assistant");
            List<Part> messageParts = new ArrayList<>();
            Part textPart = new Part("text", responseText);
            messageParts.add(textPart);
            responseMessage.setParts(messageParts);
            responseMessage.setContextId(contextId);
            responseMessage.setTaskId(taskId);
            task.setMessage(responseMessage);

            // Create artifacts with artifactId
            List<Map<String, Object>> artifacts = new ArrayList<>();
            Map<String, Object> artifact = new HashMap<>();
            artifact.put("artifactId", UUID.randomUUID().toString());
            artifact.put("name", "Response");
            
            List<Map<String, Object>> artifactParts = new ArrayList<>();
            Map<String, Object> artifactTextPart = new HashMap<>();
            artifactTextPart.put("kind", "text");
            artifactTextPart.put("text", responseText);
            artifactParts.add(artifactTextPart);
            
            artifact.put("parts", artifactParts);
            artifacts.add(artifact);
            task.setArtifacts(artifacts);

            // Return task as result
            Map<String, Object> result = new HashMap<>();
            result.put("id", task.getId());
            result.put("contextId", task.getContextId());
            result.put("status", task.getStatus());
            result.put("artifacts", task.getArtifacts());
            result.put("message", task.getMessage());

            return result;
        } catch (Exception e) {
            logger.error("Error handling message/send", e);
            throw new RuntimeException("Failed to process message: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> handleTasksGet(Object params) {
        try {
            Map<String, Object> paramsMap = objectMapper.convertValue(params, Map.class);
            String taskId = (String) paramsMap.get("taskId");
            
            Task task = executor.getTask(taskId);
            if (task == null) {
                throw new RuntimeException("Task not found: " + taskId);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("id", task.getId());
            result.put("contextId", task.getContextId());
            result.put("status", task.getStatus());
            return result;
        } catch (Exception e) {
            logger.error("Error handling tasks/get", e);
            throw new RuntimeException("Failed to get task: " + e.getMessage(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> handleTasksCancel(Object params) {
        try {
            Map<String, Object> paramsMap = objectMapper.convertValue(params, Map.class);
            String taskId = (String) paramsMap.get("taskId");
            
            Task task = executor.cancel(taskId).get();
            if (task == null) {
                throw new RuntimeException("Task not found: " + taskId);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("id", task.getId());
            result.put("contextId", task.getContextId());
            result.put("status", task.getStatus());
            return result;
        } catch (Exception e) {
            logger.error("Error handling tasks/cancel", e);
            throw new RuntimeException("Failed to cancel task: " + e.getMessage(), e);
        }
    }
}
