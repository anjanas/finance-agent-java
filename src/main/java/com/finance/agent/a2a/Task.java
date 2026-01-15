package com.finance.agent.a2a;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class Task {
    private String id;
    @JsonProperty("contextId")
    private String contextId;
    private TaskStatus status;
    private List<Map<String, Object>> artifacts;
    private Message message;
    
    @JsonIgnore
    private Map<String, Object> agentResult;

    public Task() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getContextId() { return contextId; }
    public void setContextId(String contextId) { this.contextId = contextId; }

    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }

    public List<Map<String, Object>> getArtifacts() { return artifacts; }
    public void setArtifacts(List<Map<String, Object>> artifacts) { this.artifacts = artifacts; }

    public Message getMessage() { return message; }
    public void setMessage(Message message) { this.message = message; }

    @JsonIgnore
    public Map<String, Object> getAgentResult() { return agentResult; }
    @JsonIgnore
    public void setAgentResult(Map<String, Object> agentResult) { this.agentResult = agentResult; }
}
