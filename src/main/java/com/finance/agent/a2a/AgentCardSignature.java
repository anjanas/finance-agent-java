package com.finance.agent.a2a;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentCardSignature {
    @JsonProperty("protected")
    private String protectedValue;
    private String signature;

    public AgentCardSignature() {}

    public AgentCardSignature(String protectedValue, String signature) {
        this.protectedValue = protectedValue;
        this.signature = signature;
    }

    @JsonProperty("protected")
    public String getProtected() { return protectedValue; }
    
    @JsonProperty("protected")
    public void setProtected(String protectedValue) { this.protectedValue = protectedValue; }

    public String getSignature() { return signature; }
    public void setSignature(String signature) { this.signature = signature; }
}
