package com.finance.agent.a2a;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class AgentCard {
    private String name;
    private String description;
    private String url;
    private String version;
    
    @JsonProperty("default_input_modes")
    private List<String> defaultInputModes;
    
    @JsonProperty("default_output_modes")
    private List<String> defaultOutputModes;
    
    private AgentCapabilities capabilities;
    private List<AgentSkill> skills;
    private List<AgentCardSignature> signatures;

    public AgentCard() {}

    public AgentCard(String name, String description, String url, String version,
                    List<String> defaultInputModes, List<String> defaultOutputModes,
                    AgentCapabilities capabilities, List<AgentSkill> skills,
                    List<AgentCardSignature> signatures) {
        this.name = name;
        this.description = description;
        this.url = url;
        this.version = version;
        this.defaultInputModes = defaultInputModes;
        this.defaultOutputModes = defaultOutputModes;
        this.capabilities = capabilities;
        this.skills = skills;
        this.signatures = signatures;
    }

    // Getters and setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public List<String> getDefaultInputModes() { return defaultInputModes; }
    public void setDefaultInputModes(List<String> defaultInputModes) { this.defaultInputModes = defaultInputModes; }

    public List<String> getDefaultOutputModes() { return defaultOutputModes; }
    public void setDefaultOutputModes(List<String> defaultOutputModes) { this.defaultOutputModes = defaultOutputModes; }

    public AgentCapabilities getCapabilities() { return capabilities; }
    public void setCapabilities(AgentCapabilities capabilities) { this.capabilities = capabilities; }

    public List<AgentSkill> getSkills() { return skills; }
    public void setSkills(List<AgentSkill> skills) { this.skills = skills; }

    public List<AgentCardSignature> getSignatures() { return signatures; }
    public void setSignatures(List<AgentCardSignature> signatures) { this.signatures = signatures; }
}
