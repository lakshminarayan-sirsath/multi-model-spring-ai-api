# 🤖 Multi-Model Spring AI

A Spring Boot application that routes chat requests across **multiple AI models** —
local Ollama models and Google Gemini — through a single clean REST API.

---

## 🧩 Models

| Key | Model | Provider | Use Case |
|---|---|---|---|
| `fast` | `llama3:8b` | Ollama (Local) | Quick, short answers |
| `code` | `codellama` | Ollama (Local) | Code generation |
| `gemini` | `gemini-1.5-flash` | Google GenAI (Cloud) | Complex, long answers |

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Framework | Spring Boot 3.x |
| AI Abstraction | Spring AI 1.1.4 |
| Local Models | Ollama |
| Cloud Model | Google GenAI (`spring-ai-starter-model-google-genai`) |
| API Docs | SpringDoc OpenAPI (Swagger) |
| Boilerplate | Lombok |

---

## 📁 Project Structure

```
src/main/java/com/projex/multi_model_spring_ai/
│
├── config/
│   ├── OllamaProperties.java        # Binds ai.models.* from application.yml
│   ├── AIModelConfig.java           # Creates OllamaChatModel beans (fast, code)
│   └── ChatClientConfig.java        # Creates ChatClient beans for all 3 models
│
├── service/
│   └── ChatService.java             # Routes requests to correct model
│
├── controller/
│   └── ChatController.java          # REST endpoints
│
└── exception/
    ├── AiException.java                    # Base exception
    ├── ModelNotFoundException.java         # Ollama 404
    ├── AiServiceUnavailableException.java  # Ollama down
    ├── AiQuotaExceededException.java       # Gemini quota exceeded
    ├── AiAuthException.java                # Gemini auth failure
    ├── ApiErrorResponse.java               # Standard error JSON shape
    ├── AiExceptionTranslator.java          # Local: raw → domain exceptions
    └── GlobalExceptionHandler.java         # Global: domain → HTTP responses
```

---

## ⚙️ Configuration

### `application.yml`

```yaml
spring:
  ai:
    ollama:
      base-url: http://localhost:11434
      chat:
        options:
          temperature: 0.7
          num-predict: 200

    google:
      genai:
        api-key: ${GOOGLE_API_KEY}
        chat:
          model: gemini-1.5-flash
          options:
            temperature: 0.7
            max-output-tokens: 512

ai:
  models:
    fast:
      name: llama3:8b
      temperature: 0.5
      max-tokens: 150
    code:
      name: codellama
      temperature: 0.2
      max-tokens: 400
```

### Environment Variable

```bash
export GOOGLE_API_KEY=your_gemini_api_key_here
```

---

## 🚀 Getting Started

### Prerequisites

- Java 21+
- Maven
- [Ollama](https://ollama.com) installed and running
- Google Gemini API key

### 1 — Pull Ollama Models

```bash
ollama pull llama3:8b
ollama pull codellama
```

### 2 — Set Gemini API Key

```bash
export GOOGLE_API_KEY=your_key_here
```

### 3 — Run the App

```bash
mvn spring-boot:run
```

### 4 — Open Swagger UI

```
http://localhost:8080/swagger-ui.html
```

---

## 🔌 API Endpoints

### Chat with a specific model

```
GET /api/chat/{model}?message=your message
```

| Path Variable | Values |
|---|---|
| `{model}` | `fast` \| `code` \| `gemini` |

**Example:**
```bash
curl "http://localhost:8080/api/chat/gemini?message=explain spring boot"
curl "http://localhost:8080/api/chat/code?message=write a binary search in java"
curl "http://localhost:8080/api/chat/fast?message=what is an API"
```

---

### Smart Chat — auto-routes to best model

```
GET /api/chat/smart?message=your message
```

**Routing logic:**

```
message contains "code" / "function" / "class" / "bug"  →  codellama
message length < 80 characters                           →  llama3:8b
everything else                                          →  gemini
```

**Example:**
```bash
curl "http://localhost:8080/api/chat/smart?message=write a bubble sort function"
# → routes to codellama automatically
```

---

## 🏗️ Architecture

```
application.yml
  ├── spring.ai.ollama        → OllamaApi bean (auto-config)
  └── spring.ai.google.genai  → GoogleGenAiChatModel bean (auto-config)

OllamaProperties  ←  binds ai.models.fast / ai.models.code

AIModelConfig
  ├── fastModel  →  OllamaChatModel (llama3:8b,  temp=0.5)
  └── codeModel  →  OllamaChatModel (codellama,  temp=0.2)

ChatClientConfig
  ├── fastClient    →  wraps fastModel   + system prompt
  ├── codeClient    →  wraps codeModel   + system prompt
  └── geminiClient  →  wraps GoogleGenAiChatModel (injected by type)

ChatService
  ├── chat(model, message)   →  manual routing
  └── smartChat(message)     →  auto routing

ChatController
  ├── GET /api/chat/{model}  →  chat()
  └── GET /api/chat/smart    →  smartChat()
```

---

## 🛡️ Exception Handling

Two-layer strategy — application never crashes on AI failures.

```
Request
  ↓
ChatService calls AiExceptionTranslator
  ↓ catches raw Spring AI exceptions
  ↓ throws clean domain exceptions
GlobalExceptionHandler (@RestControllerAdvice)
  ↓ catches domain exceptions
  ↓ returns structured JSON response
```

| Failure | HTTP |
|---|---|
| Ollama model not pulled | `404` |
| Ollama service is down | `503` |
| Gemini quota exceeded | `429` |
| Gemini API key invalid | `401` |
| Wrong model name | `400` |
| Unknown error | `500` |

**Error response shape:**
```json
{
  "status": 404,
  "error": "Model Not Found",
  "message": "Model 'codellama' is not available in Ollama.",
  "model": "codellama",
  "hint": "Run in terminal: ollama pull codellama",
  "timestamp": "2026-04-28T16:30:00"
}
```

> See [`EXCEPTION_HANDLING.md`](./docs/EXCEPTION_HANDLING.md) for full details.

---

## 🔑 Key Design Decisions

**Why `@Qualifier` on Ollama but type injection on Gemini?**
Ollama has 2 beans of the same type (`ChatModel`) — qualifiers distinguish them.
Gemini has only 1 auto-configured bean (`GoogleGenAiChatModel`) — type injection is safer
and survives Spring AI version upgrades.

**Why separate `AIModelConfig` and `ChatClientConfig`?**
`AIModelConfig` owns the model (connection + options).
`ChatClientConfig` owns the client (system prompt + behavior).
Single responsibility — easy to change prompts without touching model config.

**Why `OllamaChatOptions` not `OllamaOptions`?**
`OllamaOptions` does not exist in Spring AI. The correct class is `OllamaChatOptions`
from `org.springframework.ai.ollama.api`.

---

## 🐛 Common Issues

| Error | Cause | Fix |
|---|---|---|
| `model 'codellama' not found` | Model not pulled | `ollama pull codellama` |
| `Connection refused` | Ollama not running | `ollama serve` |
| `401 Unauthorized` | Bad API key | Check `GOOGLE_API_KEY` |
| `429 Too Many Requests` | Gemini quota hit | Wait or upgrade billing |
| `Cannot find bean GoogleGenAiChatModel` | Wrong import | Use `org.springframework.ai.google.genai.GoogleGenAiChatModel` |