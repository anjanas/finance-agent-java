package com.finance.agent;

import com.finance.agent.a2a.*;

import java.util.Arrays;
import java.util.List;

public class AgentCardFactory {
    public static AgentCard createAgentCard(String url) {
        AgentSkill skill = new AgentSkill(
                "expertise",
                "Financial expertise",
                "Responds to financial questions",
                Arrays.asList("finance", "purple"),
                Arrays.asList(
                        "What was Apple's revenue in Q4 2024?",
                        "Who is the CFO of Microsoft?"
                )
        );

        List<AgentCardSignature> signatures = Arrays.asList(
                new AgentCardSignature("false", "message/send"),
                new AgentCardSignature("false", "message/stream"),
                new AgentCardSignature("false", "tasks/get"),
                new AgentCardSignature("false", "tasks/cancel")
        );

        AgentCapabilities capabilities = new AgentCapabilities(true);

        return new AgentCard(
                "Finance Purple Agent",
                "Purple agent for the finance agentic benchmark",
                url,
                "0.1.0",
                Arrays.asList("text"),
                Arrays.asList("text"),
                capabilities,
                Arrays.asList(skill),
                signatures
        );
    }
}
