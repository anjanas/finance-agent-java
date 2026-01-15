# Finance Purple Agent

Purple agent to be used as baseline for the finance benchmark. 

Uses OpenAI-compatible API (Nebius) to create agent
Uses A2A protocol for communicating with other agents
Uses NEBIUS as LLM provider
Uses Spring Boot for HTTP server

## Prerequisites

- Java 21 or higher
- [Maven](https://maven.apache.org/) 3.6 or higher

## Installation

1. Clone the repository:
   ```bash
   git clone <repository-url>
   cd finance-agent-java
   ```

2. Build the project using Maven:
   ```bash
   mvn clean package
   ```

   This will:
   - Download all required dependencies
   - Compile the Java source code
   - Create an executable JAR file in `target/`

## Configuration

The server requires environment variables for configuration. Create a `.env` file in the project root:

```bash
# Required: NEBIUS API Key
NEBIUS_API_KEY=your_nebius_api_key_here

# Optional: Model configuration (defaults shown)
MODEL_PROVIDER=nebius
MODEL_NAME=moonshotai/Kimi-K2-Instruct

# Optional: MCP Server URL
MCP_SERVER=http://127.0.0.1:9020

# Optional: Log level
LOG_LEVEL=INFO

# Optional: Max iterations
MAX_ITERATIONS=20
```

## Running the Server

### Using Maven

Start the server using Maven:

```bash
mvn spring-boot:run
```

The server will start on `http://127.0.0.1:9019` by default.

### Using the JAR file

After building, run the JAR file directly:

```bash
java -jar target/finance-purple-agent-0.1.0.jar
```

### Server Options

You can customize the server host, port, and card URL:

```bash
java -jar target/finance-purple-agent-0.1.0.jar --host 0.0.0.0 --port 8080 --card-url http://example.com
```

Options:
- `--host`: Host to bind (default: `127.0.0.1`)
- `--port`: Port to bind (default: `9019`)
- `--card-url`: External URL for agent card (default: `http://{host}:{port}/`)

## Running with Docker

The project includes a Dockerfile for containerized deployment.

### Prerequisites

- [Docker](https://www.docker.com/) installed and running

### Building the Docker Image

Build the Docker image from the project root:

```bash
docker build -t finance-purple-agent .
```

This will:
- Use Maven to build the project
- Create a multi-stage Docker build
- Use Eclipse Temurin 21 JRE for runtime
- Configure the container to run the server on port 9019

### Running the Container

Run the container with port mapping:

```bash
docker run -d -p 9019:9019 --name finance-purple-agent finance-purple-agent
```

### Environment Variables

To pass environment variables (like `NEBIUS_API_KEY`) to the container:

```bash
docker run -d -p 9019:9019 \
  -e NEBIUS_API_KEY=your_api_key_here \
  -e MODEL_NAME=moonshotai/Kimi-K2-Instruct \
  --name finance-purple-agent \
  finance-purple-agent
```

### Using Environment File

You can also use a `.env` file:

```bash
docker run -d -p 9019:9019 \
  --env-file .env \
  --name finance-purple-agent \
  finance-purple-agent
```

## Testing the Server

Once the server is running, you can test it by accessing the agent card endpoint:

### Using curl

```bash
curl http://127.0.0.1:9019/card
```

### Example Response

The endpoint returns a JSON object containing the agent's metadata, including:
- `name`: "Finance Purple Agent"
- `version`: "0.1.0"
- `description`: Agent description
- `capabilities`: Agent capabilities (e.g., streaming)
- `skills`: List of agent skills with examples
- `url`: Agent service URL
- `signatures`: List of available JSON-RPC methods

## Sending Queries to the Agent

The agent supports the A2A protocol and exposes JSON-RPC 2.0 methods for sending queries. The main method for sending queries is `message/send`.

### Using the Shell Script

The easiest way to send queries is using the provided `send_query.sh` script:

```bash
# With query as argument
./send_query.sh "What was Apple revenue in Q4 2024?"

# Interactive mode (prompts for input)
./send_query.sh
```

The script will:
- Send the query to the server
- Display the agent's response
- Show task status information (Task ID, Context ID, Status, Timestamp)
- Handle errors gracefully

## Development

### Building

```bash
mvn clean compile
```

### Running Tests

```bash
mvn test
```

### Project Structure

```
src/
  main/
    java/com/finance/agent/
      Config.java              # Configuration and settings
      PurpleAgent.java         # Main agent logic
      AgentExecutor.java        # A2A protocol executor
      Tools.java               # MCP tools integration
      AgentCardFactory.java    # Agent card creation
      Server.java              # Spring Boot HTTP server
      a2a/                     # A2A protocol models
        AgentCard.java
        AgentCapabilities.java
        AgentSkill.java
        Task.java
        TaskState.java
        Message.java
        Part.java
        JsonRpcRequest.java
        JsonRpcResponse.java
    resources/
      application.properties    # Spring Boot configuration
      logback.xml              # Logging configuration
  test/
    java/com/finance/agent/    # Test files
```
