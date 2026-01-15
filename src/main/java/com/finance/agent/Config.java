package com.finance.agent;

import io.github.cdimascio.dotenv.Dotenv;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Paths;

public class Config {
    private static final Logger logger = LoggerFactory.getLogger(Config.class);
    private static final Dotenv dotenv = Dotenv.configure()
            .directory(System.getProperty("user.dir"))
            .ignoreIfMissing()
            .load();

    public static final String LOG_LEVEL = getEnv("LOG_LEVEL", "INFO");
    public static final String NEBIUS_API_KEY = getEnv("NEBIUS_API_KEY");
    public static final String MODEL_PROVIDER = getEnv("MODEL_PROVIDER", "nebius");
    public static final String MODEL_NAME = getEnv("MODEL_NAME", "moonshotai/Kimi-K2-Instruct");
    public static final String MCP_SERVER = getEnv("MCP_SERVER", "http://127.0.0.1:9020");
    public static final int MAX_ITERATIONS = Integer.parseInt(getEnv("MAX_ITERATIONS", "20"));

    private static String getEnv(String key) {
        String value = System.getenv(key);
        if (value == null) {
            value = dotenv.get(key);
        }
        return value;
    }

    private static String getEnv(String key, String defaultValue) {
        String value = getEnv(key);
        return value != null ? value : defaultValue;
    }

    static {
        configureLogger();
    }

    private static void configureLogger() {
        // Logback configuration is handled via logback.xml
        // This method can be used for programmatic configuration if needed
        logger.info("Configuration loaded: MODEL_NAME={}, MCP_SERVER={}, MAX_ITERATIONS={}", 
                MODEL_NAME, MCP_SERVER, MAX_ITERATIONS);
    }
}
