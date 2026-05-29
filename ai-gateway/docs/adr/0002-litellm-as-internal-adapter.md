# ADR-0002: LiteLLM as an internal adapter, not the public API

**Status:** Accepted
**Date:** 2026-05-19

## Context

LiteLLM provides a unified proxy over many LLM providers. We needed to decide whether to expose
LiteLLM directly to clients or wrap it behind our own API layer.

## Decision

LiteLLM is used **internally only** as one implementation of `ProviderPort`. Clients talk to our
gateway, which talks to LiteLLM (or any other provider) transparently.

The public API mimics the OpenAI contract so existing SDKs work with a base URL change only.

## Reasons

- **Replaceability.** Swapping LiteLLM for a direct provider or a different proxy requires
  changing one adapter class, not the client contract.
- **Security pipeline.** We need to run Lakera, Presidio, and TruffleHog checks on every request.
  This is impossible if clients hit LiteLLM directly.
- **Tenant isolation.** API key auth, rate limiting, and audit logging must sit in our layer.
- **Image generation.** LiteLLM does not handle image generation async jobs. We need our own
  job model for that.

## Consequences

- Two HTTP hops for text requests: client → gateway → LiteLLM → provider.
  Latency overhead is minimal (same datacenter) and acceptable given the security and control benefits.
- LiteLLM must be kept running as a sidecar/service. Its version should be pinned to avoid
  response format drift that would break `LiteLLMResponseMapper`.
- If LiteLLM introduces breaking changes to its response shape, only `LiteLLMResponseMapper`
  needs to change.
