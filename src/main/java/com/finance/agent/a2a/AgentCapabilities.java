package com.finance.agent.a2a;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentCapabilities {
    private Boolean streaming;

    public AgentCapabilities() {}

    public AgentCapabilities(Boolean streaming) {
        this.streaming = streaming;
    }

    public Boolean getStreaming() { return streaming; }
    public void setStreaming(Boolean streaming) { this.streaming = streaming; }
}
