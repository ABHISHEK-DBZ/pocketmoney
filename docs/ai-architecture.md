# PocketPilot AI — Hybrid AI Architecture

```mermaid
sequenceDiagram
    participant User
    participant UI as AiAssistantScreen
    participant Orch as HybridAiOrchestrator
    participant Local as LocalAiEngine
    participant Tools as ReadOnlyFinancialTools
    participant Proxy as Ktor /api/v1/ai/explain

    User->>UI: Ask financial question
    UI->>Orch: ask(query, consent, tools)
    Orch->>Local: answer(query, tools)
    Local->>Tools: Read-only queries (Analytics, Budgets, Goals)
    Tools-->>Local: Exact Money results
    Local-->>Orch: Local baseline answer + calculation steps
    alt cloudAiEnabled == false
        Orch-->>UI: Return Local Offline AI answer
    else cloudAiEnabled == true
        Orch->>Proxy: Sanitized prompt + RedactedAiContext
        alt Proxy succeeds
            Proxy-->>Orch: Plain-text explanation
            Orch-->>UI: Return Cloud-Enhanced answer
        else Timeout / Error / Revoked
            Orch-->>UI: Return Local Fallback answer
        end
    end
```

## Key Guarantees
- **Read-Only Enforcement:** `ReadOnlyFinancialTools` has zero mutation methods.
- **Consent & Redaction:** `cloudAiEnabled` defaults to `false`; `SensitiveDataRedactor` strips secret/card-like patterns and masks exact balances.
- **No Client Secrets:** No external AI API keys are embedded in `:composeApp`.
