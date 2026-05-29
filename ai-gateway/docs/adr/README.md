# Architecture Decision Records

ADRs capture significant design decisions and the reasoning behind them.
Before suggesting an architectural change, read the relevant ADR to understand the constraints.

| ADR | Title | Status |
|---|---|---|
| [0001](0001-async-polling-for-image-generation.md) | Async polling for image generation | Accepted |
| [0002](0002-litellm-as-internal-adapter.md) | LiteLLM as an internal adapter, not the public API | Accepted |
| [0003](0003-openai-compatible-public-api.md) | Public API mimics OpenAI contract | Accepted |

## Format

Each ADR has: **Context** (why we had to decide), **Decision** (what we chose),
**Reasons** (why), **Consequences** (tradeoffs accepted).

New ADRs are numbered sequentially. Accepted decisions are not deleted — if reversed,
the status changes to `Superseded by ADR-XXXX`.
