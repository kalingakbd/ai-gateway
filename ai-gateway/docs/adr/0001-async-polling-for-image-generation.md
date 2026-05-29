# ADR-0001: Async polling for image generation

**Status:** Accepted
**Date:** 2026-05-19

## Context

Image generation takes 10–60+ seconds depending on the provider and model. We needed to decide
how the client receives the result.

Three options were considered:

1. **Synchronous** — hold the HTTP connection open until the image is ready.
2. **Async + polling** — return a job ID immediately (202), client polls for status.
3. **Webhooks only** — return a job ID immediately, push result to a client-provided URL.

## Decision

**Async + polling (option 2), with webhook as an optional future enhancement.**

The image generation endpoint (`POST /v1/images/generations`) returns 202 Accepted with a `job_id`
immediately. The client polls `GET /v1/images/jobs/{jobId}` until `status` is `COMPLETED` or `FAILED`.
A `webhook_url` field is accepted in the request body but not yet processed — it is stored on the job
for a future push notification layer.

## Reasons

**Against synchronous:**
- Image generation regularly exceeds 30s, beyond load balancer and client timeout defaults.
- A single slow provider outage would exhaust the HTTP thread pool.
- Retries from impatient clients would create duplicate jobs.

**Against webhooks-only:**
- Requires clients to expose a public HTTPS endpoint, which many internal/mobile clients cannot do.
- Adds operational complexity (delivery guarantees, retry logic, signature verification) before we
  have validated the image generation feature at all.

**For polling:**
- Works for every client type with no infrastructure requirement on the client side.
- Simple to implement correctly.
- Polling and webhooks share the same job model — we can add webhook push later without changing
  the client-facing contract or the DB schema (`webhook_url` column already exists).

## Consequences

- Clients must poll. The `GET /v1/images/jobs/{jobId}` response includes no `Retry-After` hint yet
  (TODO: add it so clients know a reasonable interval, e.g. 5 seconds).
- A `@Scheduled` reaper runs every 60 seconds to mark stale `PROCESSING` jobs as `FAILED`.
  The TTL is configurable via `aigateway.image.job-ttl-minutes` (default 60).
- Image job rows accumulate in the `image_jobs` table. A cleanup job to archive or delete
  completed/failed jobs older than N days is not yet implemented.
