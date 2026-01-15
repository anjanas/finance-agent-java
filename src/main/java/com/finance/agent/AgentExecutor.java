package com.finance.agent;

import com.finance.agent.a2a.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;

public class AgentExecutor {
    private static final Logger logger = LoggerFactory.getLogger(AgentExecutor.class);
    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final Set<TaskState> TERMINAL_STATES = Set.of(
            TaskState.completed, TaskState.canceled, TaskState.failed, TaskState.rejected
    );

    private final String model;
    private final int temperature;
    private final Map<String, PurpleAgent> agents = new HashMap<>();
    private final Map<String, Task> tasks = new HashMap<>();

    public AgentExecutor(String model, int temperature) {
        this.model = model;
        this.temperature = temperature;
    }

    public CompletableFuture<Task> execute(Message message, String taskId, String contextId) {
        return CompletableFuture.supplyAsync(() -> {
            // Get or create task
            Task task = tasks.get(taskId);
            if (task != null && task.getStatus() != null &&
                    TERMINAL_STATES.contains(task.getStatus().getState())) {
                throw new RuntimeException("Task " + taskId + " already processed (state: " +
                        task.getStatus().getState() + ")");
            }

            if (task == null) {
                task = new Task();
                task.setId(taskId);
                task.setContextId(contextId);
                TaskStatus status = new TaskStatus(TaskState.working);
                task.setStatus(status);
                tasks.put(taskId, task);
            }

            // Get or create agent
            PurpleAgent agent = agents.get(contextId);
            if (agent == null) {
                agent = new PurpleAgent(model, temperature, contextId);
                agents.put(contextId, agent);
            }

            // Check if this is a new conversation
            boolean isNew = agent.getConversationHistory().isEmpty();
            String messageText = getMessageText(message);

            try {
                // Update task status to working
                task.getStatus().setState(TaskState.working);
                task.getStatus().setTimestamp(Instant.now());

                // Process message
                Map<String, Object> agentResult = agent.processMessage(messageText, isNew).get();

                // Store the agent result in the task for later retrieval in Server
                task.setAgentResult(agentResult);

                // Update task to completed
                task.getStatus().setState(TaskState.completed);
                task.getStatus().setTimestamp(Instant.now());

                return task;
            } catch (Exception e) {
                logger.error("Agent error: {}", e.getMessage(), e);
                task.getStatus().setState(TaskState.failed);
                task.getStatus().setTimestamp(Instant.now());
                throw new RuntimeException("Agent execution failed: " + e.getMessage(), e);
            }
        });
    }

    private String getMessageText(Message message) {
        if (message.getParts() == null || message.getParts().isEmpty()) {
            return "";
        }
        return message.getParts().stream()
                .filter(part -> "text".equals(part.getKind()) && part.getText() != null)
                .map(Part::getText)
                .findFirst()
                .orElse("");
    }

    public Task getTask(String taskId) {
        return tasks.get(taskId);
    }

    public CompletableFuture<Task> cancel(String taskId) {
        return CompletableFuture.supplyAsync(() -> {
            Task task = tasks.get(taskId);
            if (task != null) {
                task.getStatus().setState(TaskState.canceled);
                task.getStatus().setTimestamp(Instant.now());
            }
            return task;
        });
    }
}
