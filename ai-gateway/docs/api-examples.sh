#!/bin/bash
# AI Gateway — API Examples
# Usage: bash docs/api-examples.sh
# Or copy individual curls and run them directly.

# ─── Variables — edit these ───────────────────────────────────
BASE_URL="http://localhost:9266"
MASTER_KEY="change-me-before-production"
API_KEY="ak-replace-with-your-key"       # fill in after step 3
TENANT_ID="replace-with-tenant-id"       # fill in after step 1
JOB_ID="replace-with-job-id"             # fill in after step 11
# ──────────────────────────────────────────────────────────────


# ── BOOTSTRAP ─────────────────────────────────────────────────

# 1. Create a tenant
curl -s -X POST "$BASE_URL/admin/tenants" \
  -H "Content-Type: application/json" \
  -H "X-Master-Key: $MASTER_KEY" \
  -d '{ "name": "My Tenant" }' | jq .

# 2. List tenants
curl -s "$BASE_URL/admin/tenants" \
  -H "X-Master-Key: $MASTER_KEY" | jq .

# 3. Create an API key  (raw_key is only shown once — save it)
curl -s -X POST "$BASE_URL/admin/tenants/$TENANT_ID/api-keys" \
  -H "Content-Type: application/json" \
  -H "X-Master-Key: $MASTER_KEY" \
  -d '{ "label": "test key", "rate_limit_rpm": 60 }' | jq .

# 4. List API keys for a tenant
curl -s "$BASE_URL/admin/tenants/$TENANT_ID/api-keys" \
  -H "X-Master-Key: $MASTER_KEY" | jq .

# 5. Revoke an API key
# curl -s -X DELETE "$BASE_URL/admin/api-keys/KEY_ID" \
#   -H "X-Master-Key: $MASTER_KEY"


# ── CHAT COMPLETIONS ──────────────────────────────────────────

# 6. Chat completion (non-streaming)
curl -s -X POST "$BASE_URL/v1/chat/completions" \
  -H "Content-Type: application/json" \
  -H "X-API-Key: $API_KEY" \
  -d '{
    "model": "gpt-4o",
    "messages": [
      { "role": "system", "content": "You are a helpful assistant." },
      { "role": "user",   "content": "Hello, what is 2+2?" }
    ],
    "max_tokens": 256,
    "temperature": 0.7
  }' | jq .

# 7. Chat completion (streaming)
curl -s -X POST "$BASE_URL/v1/chat/completions" \
  -H "Content-Type: application/json" \
  -H "X-API-Key: $API_KEY" \
  -d '{
    "model": "gpt-4o",
    "messages": [{ "role": "user", "content": "Write a haiku about APIs." }],
    "stream": true
  }'

# 8. Chat — claude model alias
curl -s -X POST "$BASE_URL/v1/chat/completions" \
  -H "Content-Type: application/json" \
  -H "X-API-Key: $API_KEY" \
  -d '{
    "model": "claude-3-5-sonnet",
    "messages": [{ "role": "user", "content": "Explain REST in one sentence." }]
  }' | jq .


# ── EMBEDDINGS ────────────────────────────────────────────────

# 9. Generate embeddings
curl -s -X POST "$BASE_URL/v1/embeddings" \
  -H "Content-Type: application/json" \
  -H "X-API-Key: $API_KEY" \
  -d '{
    "model": "text-embedding-3-small",
    "input": "The quick brown fox jumps over the lazy dog"
  }' | jq .


# ── IMAGE GENERATION ──────────────────────────────────────────

# 10. Submit image generation job  (returns 202 + job_id)
curl -s -X POST "$BASE_URL/v1/images/generations" \
  -H "Content-Type: application/json" \
  -H "X-API-Key: $API_KEY" \
  -d '{
    "model": "nanobanana-v1",
    "prompt": "A futuristic city at sunset, cinematic lighting, 4K",
    "size": "1024x1024",
    "quality": "standard",
    "n": 1
  }' | jq .

# 11. Poll image job status
curl -s "$BASE_URL/v1/images/jobs/$JOB_ID" \
  -H "X-API-Key: $API_KEY" | jq .

# 12. Cancel a pending image job
curl -s -X DELETE "$BASE_URL/v1/images/jobs/$JOB_ID" \
  -H "X-API-Key: $API_KEY"


# ── MODELS ────────────────────────────────────────────────────

# 13. List available models
curl -s "$BASE_URL/v1/models" \
  -H "X-API-Key: $API_KEY" | jq .
