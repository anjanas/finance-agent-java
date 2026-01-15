package com.finance.agent.a2a;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class TaskStatus {
    private TaskState state;
    private Instant timestamp;

    public TaskStatus() {}

    public TaskStatus(TaskState state) {
        this.state = state;
        this.timestamp = Instant.now();
    }

    public TaskState getState() { return state; }
    public void setState(TaskState state) { this.state = state; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}
