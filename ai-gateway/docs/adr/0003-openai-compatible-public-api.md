# ADR-0003: Public API mimics OpenAI contract

**Status:** Accepted
**Date:** 2026-05-19

## Context

We needed to decide the shape of the public API clients call.

## Decision

The gateway's public endpoints mirror the OpenAI REST API:
- `POST /v1/chat/completions` — same request/response shape as OpenAI
- `POST /v1/embeddings` — same shape
- `GET /v1/models` — same shape

Image generation diverges deliberately (see ADR-0001) because OpenAI's image API is synchronous
and our async job model is incompatible with it.

## Reasons

- Existing clients using the OpenAI SDK can switch to this gateway with a base URL change only.
- No custom SDK needed for consumers.
- Widely understood contract — less documentation burden.

## Consequences

- We are constrained by OpenAI's field names (e.g. `max_tokens`, snake_case). We accept this.
- If OpenAI changes its API shape in a breaking way, we must update our DTOs to match.
- The `model` field in requests is treated as a **model alias** by this gateway — it is mapped
  to a real provider model via `route_rules`, not passed through verbatim (unless no rule matches).
