# 🛡️ Exception Handling — Multi-Model Spring AI

> This document explains how errors are caught, translated, and returned as clean JSON responses
> when any AI model (Ollama or Gemini) fails — without crashing the application.

---

## 📋 Table of Contents

- [Why Exception Handling?](#-why-exception-handling)
- [Exception Scenarios](#-exception-scenarios)
- [Architecture Overview](#-architecture-overview)
- [Two Layers Explained](#-two-layers-explained)
- [Custom Exception Classes](#-custom-exception-classes)
- [Request Flow — Step by Step](#-request-flow--step-by-step)
- [Sample Error Responses](#-sample-error-responses)
- [Quick Reference](#-quick-reference)

---

## ❓ Why Exception Handling?

Without proper exception handling, a single failure like **Ollama not running** or
**Gemini quota exceeded** would cause the entire application to crash with an ugly 500 error
and a 200-line Java stack trace.

**With our setup:**

| Without Handling ❌ | With Handling ✅ |
|---|---|
| 500 Internal Server Error | Clean JSON with exact error + fix hint |
| Full Java stack trace exposed | User-friendly message only |
| App behaves unpredictably | Every failure handled gracefully |
| No actionable info | `hint` field tells you exactly what to do |

---

## ⚠️ Exception Scenarios

These are all the AI failure cases our application handles:

| Scenario | Trigger | HTTP Status |
|---|---|---|
| Ollama model not downloaded | `ollama pull` was never run | `404 Not Found` |
| Ollama service is down | `ollama serve` not running | `503 Service Unavailable` |
| Gemini quota exceeded | Free tier limit hit or billing ended | `429 Too Many Requests` |
| Gemini API key invalid/expired | Wrong or rotated `GOOGLE_API_KEY` | `401 Unauthorized` |
| Wrong model name in request | e.g. `/api/chat/xyz` | `400 Bad Request` |
| Any other unexpected error | Unknown AI failure | `500 Internal Server Error` |

---

## 🏗️ Architecture Overview

```
┌─────────────────────────────────────────────────────────┐
│                    HTTP Request                          │
└─────────────────────┬───────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────┐
│                  ChatController                          │
│         Receives request, calls ChatService              │
└─────────────────────┬───────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────┐
│                   ChatService                            │
│         Routes to correct AI client                      │
│         (fast → llama3, code → codellama,                │
│          gemini → Gemini API)                            │
└─────────────────────┬───────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────┐
│            AiExceptionTranslator   ◄── LOCAL LAYER       │
│                                                          │
│  Catches raw Spring AI exceptions:                       │
│    NonTransientAiException (404/429/401)                 │
│    ResourceAccessException (connection refused)          │
│                                                          │
│  Translates them into clean domain exceptions:           │
│    → ModelNotFoundException                              │
│    → AiServiceUnavailableException                       │
│    → AiQuotaExceededException                            │
│    → AiAuthException                                     │
└─────────────────────┬───────────────────────────────────┘
                      │  throws clean domain exception
                      ▼
┌─────────────────────────────────────────────────────────┐
│          GlobalExceptionHandler  ◄── GLOBAL LAYER        │
│          @RestControllerAdvice                           │
│                                                          │
│  Catches domain exceptions and returns:                  │
│    → Correct HTTP status code                            │
│    → Clean JSON body (status, error, message, hint)      │
│    → Timestamp                                           │
└─────────────────────┬───────────────────────────────────┘
                      │
                      ▼
┌─────────────────────────────────────────────────────────┐
│              HTTP Response (JSON)                        │
│   { status, error, message, model, hint, timestamp }     │
└─────────────────────────────────────────────────────────┘
```

---

## 🔵 Two Layers Explained

Our exception handling is split into **2 clear layers** — each with a specific job.

### Layer 1 — `AiExceptionTranslator` (Local / Service Layer)

```
JOB: Catch messy Spring AI exceptions → throw clean domain exceptions
WHERE: Called directly inside ChatService for every AI call
WHY: Spring AI throws raw exceptions with HTTP codes buried in message strings.
     We parse those and throw meaningful, typed exceptions instead.
```

**Example — what it does internally:**

```
Spring AI throws:
  NonTransientAiException: HTTP 404 - {"error":"model 'codellama' not found"}

AiExceptionTranslator sees "404" in the message → throws:
  ModelNotFoundException("codellama")
     message: "Model 'codellama' is not available. Run: ollama pull codellama"
```

---

### Layer 2 — `GlobalExceptionHandler` (Global / Controller Layer)

```
JOB: Catch domain exceptions → return proper HTTP JSON response
WHERE: @RestControllerAdvice — intercepts ALL controllers automatically
WHY: One central place to control every error response format.
     No try-catch needed in controllers.
```

**Spring Boot annotations used:**

```java
@RestControllerAdvice   // = @ControllerAdvice + @ResponseBody
                        // Intercepts exceptions from ALL @RestControllers
                        // Returns JSON automatically (no extra config)

@ExceptionHandler(ModelNotFoundException.class)
                        // Maps one specific exception type
                        // to one handler method
```

> 💡 **`@RestControllerAdvice` vs `@ControllerAdvice`**
> - `@ControllerAdvice` → for MVC apps, returns HTML views
> - `@RestControllerAdvice` → for REST APIs, returns JSON ✅ *(what we use)*

---

## 📦 Custom Exception Classes

All exceptions extend a common `AiException` base class, which carries the `model` name.

```
AiException (base)
│   fields: model, message
│
├── ModelNotFoundException
│       When: Ollama returns 404 (model not pulled)
│       HTTP: 404
│
├── AiServiceUnavailableException
│       When: Ollama process is not running
│       HTTP: 503
│
├── AiQuotaExceededException
│       When: Gemini API quota or billing limit hit
│       HTTP: 429
│
└── AiAuthException
        When: GOOGLE_API_KEY is invalid or expired
        HTTP: 401
```

---

## 🔄 Request Flow — Step by Step

Here's exactly what happens when you call `/api/chat/code?message=write a function`:

```
Step 1: Request hits ChatController
        GET /api/chat/code?message=write a function

Step 2: ChatService routes to codeClient (codellama)
        translator.execute("codellama", () -> codeClient.prompt()...call().content())

Step 3: AiExceptionTranslator wraps the call
        ├─ IF success → return response string normally
        └─ IF Ollama returns 404 →
              catches NonTransientAiException
              sees "404" + "not found" in message
              throws ModelNotFoundException("codellama")

Step 4: GlobalExceptionHandler catches ModelNotFoundException
        @ExceptionHandler(ModelNotFoundException.class)
        builds ApiErrorResponse { status=404, hint="ollama pull codellama" }
        returns ResponseEntity with HTTP 404

Step 5: Client receives clean JSON
        {
          "status": 404,
          "error": "Model Not Found",
          "message": "Model 'codellama' is not available in Ollama.",
          "model": "codellama",
          "hint": "Run in terminal: ollama pull codellama",
          "timestamp": "2026-04-28T16:30:00"
        }
```

---

## 📬 Sample Error Responses

### ✅ Success Response
```
GET /api/chat/fast?message=hello
HTTP 200 OK

"Hello! How can I help you today?"
```

---

### ❌ Ollama Model Not Pulled → 404
```
GET /api/chat/code?message=write a sort function
HTTP 404 Not Found
```
```json
{
  "status": 404,
  "error": "Model Not Found",
  "message": "Model 'codellama' is not available in Ollama. Run: ollama pull codellama",
  "model": "codellama",
  "hint": "Run in terminal: ollama pull codellama",
  "timestamp": "2026-04-28T16:30:00"
}
```

---

### ❌ Ollama Service Is Down → 503
```
GET /api/chat/fast?message=hello
HTTP 503 Service Unavailable
```
```json
{
  "status": 503,
  "error": "AI Service Unavailable",
  "message": "AI service is unreachable for model: llama3:8b",
  "model": "llama3:8b",
  "hint": "Ensure Ollama is running: ollama serve",
  "timestamp": "2026-04-28T16:30:00"
}
```

---

### ❌ Gemini Quota Exceeded → 429
```
GET /api/chat/gemini?message=explain quantum computing
HTTP 429 Too Many Requests
```
```json
{
  "status": 429,
  "error": "API Quota Exceeded",
  "message": "API quota exceeded or billing limit reached for: gemini-1.5-flash",
  "model": "gemini-1.5-flash",
  "hint": "Check your Gemini billing at console.cloud.google.com or wait for quota reset",
  "timestamp": "2026-04-28T16:30:00"
}
```

---

### ❌ Gemini API Key Invalid → 401
```
GET /api/chat/gemini?message=hello
HTTP 401 Unauthorized
```
```json
{
  "status": 401,
  "error": "Authentication Failed",
  "message": "API key is invalid or expired for: gemini-1.5-flash",
  "model": "gemini-1.5-flash",
  "hint": "Verify GOOGLE_API_KEY env variable is set and not expired",
  "timestamp": "2026-04-28T16:30:00"
}
```

---

### ❌ Wrong Model Name → 400
```
GET /api/chat/xyz?message=hello
HTTP 400 Bad Request
```
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Unknown model: [xyz]. Valid options: fast | code | gemini",
  "model": "unknown",
  "hint": "Valid model values: fast | code | gemini",
  "timestamp": "2026-04-28T16:30:00"
}
```

---

## 📌 Quick Reference

### Files Involved

| File | Layer | Job |
|---|---|---|
| `AiException.java` | Domain | Base exception class |
| `ModelNotFoundException.java` | Domain | Ollama 404 |
| `AiServiceUnavailableException.java` | Domain | Ollama down |
| `AiQuotaExceededException.java` | Domain | Gemini quota |
| `AiAuthException.java` | Domain | Gemini auth fail |
| `ApiErrorResponse.java` | DTO | Standard error JSON shape |
| `AiExceptionTranslator.java` | Local | Translates raw → domain exceptions |
| `GlobalExceptionHandler.java` | Global | Maps domain exceptions → HTTP responses |

---

### Ollama Quick Fix Commands

```bash
# Check if Ollama is running
ollama list

# Start Ollama
ollama serve

# Pull missing models
ollama pull llama3:8b
ollama pull codellama
```

### Gemini Quick Fix

```bash
# Set API key in environment
export GOOGLE_API_KEY=your_key_here

# Verify key is set
echo $GOOGLE_API_KEY
```

---

> **Rule:** The application will never crash due to an AI model failure.
> Every error is caught, translated, and returned as a structured JSON response with an actionable hint.