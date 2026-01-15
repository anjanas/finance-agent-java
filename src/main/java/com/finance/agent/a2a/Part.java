package com.finance.agent.a2a;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class Part {
    private String kind;
    private String text;
    private Object data;

    public Part() {}

    public Part(String kind, String text) {
        this.kind = kind;
        this.text = text;
    }

    public Part(String kind, Object data) {
        this.kind = kind;
        this.data = data;
    }

    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public Object getData() { return data; }
    public void setData(Object data) { this.data = data; }
}
