package com.finance.agent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Test class to verify MCP server connectivity and response parsing.
 */
public class ToolsTest {
    
    private static final String MCP_SERVER_URL = "http://127.0.0.1:9020";
    private Tools tools;
    
    @BeforeEach
    public void setUp() {
        // Use a test context ID
        tools = new Tools(MCP_SERVER_URL, "test-context-id");
    }
    
    @Test
    public void testConnectToMCPServer() {
        System.out.println("Testing MCP server connection...");
        
        try {
            CompletableFuture<List<Map<String, Object>>> toolsFuture = tools.getTools();
            List<Map<String, Object>> toolList = toolsFuture.get();
            
            // Verify we got a response
            assertNotNull(toolList, "Tool list should not be null");
            assertFalse(toolList.isEmpty(), "Tool list should not be empty");
            
            System.out.println("Successfully connected to MCP server!");
            System.out.println("Number of tools retrieved: " + toolList.size());
            
            // Verify tool structure
            for (Map<String, Object> tool : toolList) {
                assertNotNull(tool, "Tool should not be null");
                assertEquals("function", tool.get("type"), "Tool type should be 'function'");
                
                @SuppressWarnings("unchecked")
                Map<String, Object> function = (Map<String, Object>) tool.get("function");
                assertNotNull(function, "Function should not be null");
                assertNotNull(function.get("name"), "Tool name should not be null");
                assertNotNull(function.get("description"), "Tool description should not be null");
                
                System.out.println("  - Tool: " + function.get("name"));
                System.out.println("    Description: " + function.get("description"));
            }
            
        } catch (Exception e) {
            fail("Failed to connect to MCP server or parse response: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    @Test
    public void testCallTool() {
        System.out.println("Testing MCP tool call...");
        
        try {
            // First get the list of tools
            List<Map<String, Object>> toolList = tools.getTools().get();
            assertFalse(toolList.isEmpty(), "Should have at least one tool available");
            
            // Get the first tool name
            @SuppressWarnings("unchecked")
            Map<String, Object> firstTool = toolList.get(0);
            @SuppressWarnings("unchecked")
            Map<String, Object> function = (Map<String, Object>) firstTool.get("function");
            String toolName = (String) function.get("name");
            
            System.out.println("Calling tool: " + toolName);
            
            // Try to call the tool with minimal arguments
            // Note: This might fail if required parameters are missing, but we're testing connectivity
            Map<String, Object> args = new java.util.HashMap<>();
            
            CompletableFuture<Map<String, Object>> resultFuture = tools.callTool(toolName, args);
            Map<String, Object> result = resultFuture.get();
            
            assertNotNull(result, "Tool call result should not be null");
            
            System.out.println("Tool call completed. Result keys: " + result.keySet());
            
            // The result might be an error if required parameters are missing, which is OK for connectivity test
            if (result.containsKey("success") && !(Boolean) result.get("success")) {
                System.out.println("  Note: Tool call returned error (expected if required params missing): " + 
                                 result.get("error"));
            } else {
                System.out.println("  Tool call succeeded!");
            }
            
        } catch (Exception e) {
            // For connectivity test, we mainly care that we can reach the server
            // Tool-specific errors are acceptable
            System.out.println("Tool call test completed with exception (may be expected): " + e.getMessage());
            // Don't fail the test if it's just a parameter validation error
            if (e.getMessage() != null && !e.getMessage().contains("required") && 
                !e.getMessage().contains("parameter") && !e.getMessage().contains("argument")) {
                fail("Unexpected error during tool call: " + e.getMessage());
            }
        }
    }
    
    @Test
    public void testMCPServerResponseFormat() {
        System.out.println("Testing MCP server response format parsing...");
        
        try {
            List<Map<String, Object>> toolList = tools.getTools().get();
            
            // Verify response structure matches expected format
            for (Map<String, Object> tool : toolList) {
                // Check required fields
                assertTrue(tool.containsKey("type"), "Tool should have 'type' field");
                assertTrue(tool.containsKey("function"), "Tool should have 'function' field");
                
                @SuppressWarnings("unchecked")
                Map<String, Object> function = (Map<String, Object>) tool.get("function");
                assertTrue(function.containsKey("name"), "Function should have 'name' field");
                assertTrue(function.containsKey("description"), "Function should have 'description' field");
                assertTrue(function.containsKey("parameters"), "Function should have 'parameters' field");
                
                System.out.println("Response format validation passed for tool: " + function.get("name"));
            }
            
        } catch (Exception e) {
            fail("Failed to parse MCP server response format: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
