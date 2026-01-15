package com.finance.agent.a2a;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class JsonRpcResponse {
    @JsonProperty("jsonrpc")
    private String jsonrpc = "2.0";
    
    private Object result;
    private JsonRpcError error;
    private Object id;

    public JsonRpcResponse() {}

    public String getJsonrpc() { return jsonrpc; }
    public void setJsonrpc(String jsonrpc) { this.jsonrpc = jsonrpc; }

    public Object getResult() { return result; }
    public void setResult(Object result) { this.result = result; }

    public JsonRpcError getError() { return error; }
    public void setError(JsonRpcError error) { this.error = error; }

    public Object getId() { return id; }
    public void setId(Object id) { this.id = id; }
}
