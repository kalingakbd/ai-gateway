# AI Gateway — Project Reference

## Overview
Provider-agnostic AI Gateway built with **Java 21 / Spring Boot 3.3.5**.
Clients call this gateway using the OpenAI API contract (base URL swap only).
Internally, LiteLLM is one provider adapter among many — it can be replaced without touching business logic.

Package root: `io.kbd.aigateway`

---

## Tech Stack
| Concern | Choice |
|---|---|
| Framework | Spring Boot 3.3.5 (MVC, not WebFlux) |
| Language | Java 17+ (compiled at Java 17; compatible with 17, 18, 19, 20, 21) |
| Persistence | Spring Data JPA + PostgreSQL |
| Migrations | Flyway (`src/main/resources/db/migration/`) |
| HTTP client | Spring WebClient (for provider calls) |
| API docs | springdoc-openapi 2.6.0 → `/swagger-ui.html` |
| Auth | Stateless API key via `X-API-Key` header (SHA-256 hashed) |
| Async | `@Async` with named thread pools (`imageJobExecutor`, `providerCallExecutor`) |
| Distributed lock | ShedLock 6.3 + Redis — prevents `@Scheduled` reaper from running on all instances simultaneously |
| Cache / rate limit | Redis (also used by ShedLock; rate limiting implementation pending) |
| Testing | JUnit 5 + Mockito + `@WebMvcTest` + H2 (test profile) |

---

## Package Structure

```
src/main/java/io/kbd/aigateway/
│
├── AiGatewayApplication.java           — main entry point
│
├── api/                                — public HTTP layer
│   ├── controller/
│   │   ├── ChatController              — POST /v1/chat/completions (streaming + non-streaming)
│   │   ├── EmbeddingController         — POST /v1/embeddings
│   │   ├── ImageController             — POST /v1/images/generations, GET/DELETE /v1/images/jobs/{id}
│   │   ├── ModelController             — GET /v1/models
│   │   └── AdminController             — /admin/** (tenant, API key, route CRUD)
│   ├── dto/
│   │   ├── request/                    — ChatRequest, Message, EmbeddingRequest, ImageGenerationRequest
│   │   └── response/                   — ChatResponse, ChatStreamChunk, EmbeddingResponse, ImageJobResponse, ModelListResponse
│   └── advice/
│       └── GlobalExceptionHandler      — RFC 9457 ProblemDetail responses
│
├── config/
│   ├── OpenApiConfig                   — Swagger info, servers, X-API-Key security scheme
│   ├── SecurityConfig                  — filter chain, Swagger/actuator permit-all, /admin ADMIN role
│   ├── WebClientConfig                 — named WebClient beans per provider
│   └── AsyncConfig                     — thread pools + @EnableScheduling
│
├── domain/                             — core business logic, no Spring/JPA imports
│   ├── model/
│   │   ├── GatewayRequest              — canonical internal chat/embed request (@Value @Builder @With)
│   │   ├── GatewayResponse             — canonical internal response
│   │   ├── ImageJob                    — image job state (@Value @Builder @With)
│   │   ├── ImageJobStatus              — PENDING | PROCESSING | COMPLETED | FAILED | CANCELLED
│   │   └── Provider                    — LITELLM | NANOBANANA | OPENAI | ANTHROPIC | STABILITY_AI
│   ├── port/                           — outbound interfaces (implemented by persistence/provider layers)
│   │   ├── ProviderPort                — chat(), chatStream(), embed(), provider()
│   │   ├── ImageProviderPort           — submit(), fetchResult(), supportsAsyncPolling(), provider()
│   │   ├── ApiKeyRepository            — findByKeyHash(), findById()
│   │   └── ImageJobRepository          — save(), findById(), findByStatus(), findStaleJobs()
│   └── service/
│       ├── ChatService                 — authenticate → safety → route → call provider → audit → respond
│       ├── ImageGenerationService      — submit job, poll status, cancel; @Async dispatch + @Scheduled reaper
│       └── ModelRegistryService        — list available model aliases from route_rules
│
├── provider/                           — outbound provider adapters
│   ├── litellm/                        — implements ProviderPort
│   │   ├── LiteLLMAdapter
│   │   ├── LiteLLMProperties           — @ConfigurationProperties(prefix="aigateway.provider.litellm")
│   │   ├── LiteLLMRequestMapper        — GatewayRequest → LiteLLM JSON body
│   │   └── LiteLLMResponseMapper       — LiteLLM JSON → GatewayResponse
│   └── image/
│       └── nanobanana/                 — implements ImageProviderPort
│           ├── NanobananaAdapter
│           ├── NanobananaProperties     — @ConfigurationProperties(prefix="aigateway.provider.nanobanana")
│           ├── NanobananaRequestMapper
│           └── NanobananaResponseMapper
│
├── routing/
│   ├── RoutingStrategy                 — interface: resolve(GatewayRequest) → RouteResolution
│   ├── ConfigDrivenRouter              — DB-driven; tenant-specific rule beats global; falls back to config default
│   └── model/
│       └── RouteResolution             — record(Provider provider, String resolvedModel)
│
├── security/
│   ├── filter/
│   │   ├── ApiKeyAuthFilter            — SHA-256 hashes X-API-Key, looks up api_keys, sets SecurityContext
│   │   └── RateLimitFilter             — stub; token-bucket per apiKeyId (TODO: Redis/Caffeine)
│   ├── model/
│   │   ├── AuthenticatedClient         — implements UserDetails; carries tenantId, apiKeyId, rateLimitRpm
│   │   ├── SafetyResult                — passed flag + violation list
│   │   └── SafetyViolation             — checkType, severity, detail
│   ├── SecurityBlockException          — extends ResponseStatusException; carries blockReason string
│   ├── pipeline/
│   │   ├── SafetyCheck                 — interface: check(), isEnabled(), order(), blockReason()
│   │   ├── SafetyPipeline              — runs enabled checks in order(); throws SecurityBlockException on block
│   │   ├── LakeraGuardCheck            — stub; @ConditionalOnProperty(safety.lakera.enabled=true)
│   │   ├── TruffleHogCheck             — delegates to SecurityPipelineService; @ConditionalOnProperty(secret-scanning.enabled=true)
│   │   └── PresidioCheck               — stub; @ConditionalOnProperty(safety.presidio.enabled=true)
│   └── scanner/                        — secret scanning abstraction (pluggable backends)
│       ├── AiSecurityScanner           — interface: scan(ScanRequest) → ScanResult
│       ├── ScanRequest                 — tenantId + List<Message> to scan
│       ├── ScanResult                  — passed flag + List<Violation>; factory ok()/blocked()
│       ├── Violation                   — detectorName, ViolationSeverity, message (never the secret value)
│       ├── ViolationSeverity           — HIGH | MEDIUM | LOW
│       ├── SecurityPipelineService     — orchestrates all AiSecurityScanner beans
│       └── trufflehog/
│           ├── TruffleHogClient        — interface: scan(String text) → List<Violation>
│           ├── LocalRegexSecretScanner — regex-based; always active when scanning is enabled
│           ├── CliTruffleHogClient     — spawns trufflehog subprocess; additionally active when mode=cli
│           ├── SecretScanner           — implements AiSecurityScanner; runs all TruffleHogClient beans
│           ├── SecretScannerProperties — @ConfigurationProperties(aigateway.security.secret-scanning)
│           └── SecretScannerConfig     — @Configuration; always registers LocalRegexSecretScanner, adds CliTruffleHogClient when mode=cli
│
├── observability/
│   ├── RequestAuditLogger              — @Async write to request_logs; never blocks response
│   └── TokenUsageRecorder              — stub; push to metrics backend (Prometheus/Datadog)
│
└── persistence/
    ├── entity/                         — JPA entities (Lombok @Getter @Setter @Builder)
    │   ├── TenantEntity                → tenants
    │   ├── ApiKeyEntity                → api_keys
    │   ├── RouteRuleEntity             → route_rules
    │   ├── RequestLogEntity            → request_logs
    │   └── ImageJobEntity              → image_jobs
    ├── repository/                     — Spring Data JPA interfaces
    │   ├── ApiKeyJpaRepository
    │   ├── TenantJpaRepository
    │   ├── RouteRuleJpaRepository
    │   ├── RequestLogJpaRepository
    │   └── ImageJobJpaRepository
    └── adapter/                        — bridge between domain ports and JPA repositories
        ├── ApiKeyRepositoryAdapter     — implements ApiKeyRepository
        └── ImageJobRepositoryAdapter   — implements ImageJobRepository (handles JSON serialization for lists)
```

---

## Database Schema

### `tenants`
Top-level owner of all resources.
```
id          VARCHAR(36)   PK
name        VARCHAR(255)  UNIQUE
status      VARCHAR(20)   ACTIVE | SUSPENDED
created_at  TIMESTAMPTZ
```

### `api_keys`
Client credentials. Raw key is never stored — only SHA-256 hash.
```
id              VARCHAR(36)   PK
tenant_id       VARCHAR(36)   FK → tenants.id (CASCADE DELETE)
key_hash        VARCHAR(64)   UNIQUE INDEX
label           VARCHAR(255)
status          VARCHAR(20)   ACTIVE | REVOKED
rate_limit_rpm  INTEGER       null = use system default
admin_key       BOOLEAN       grants /admin/* access
expires_at      TIMESTAMPTZ   null = never expires
created_at      TIMESTAMPTZ
```

### `route_rules`
Maps client-facing model alias → actual provider + model.
`tenant_id` nullable: null = global default, non-null = tenant override (takes priority).
```
id           VARCHAR(36)   PK
tenant_id    VARCHAR(36)   nullable (no FK — intentional)
model_alias  VARCHAR(255)  what the client sends: "gpt-4o"
provider     VARCHAR(50)   LITELLM | NANOBANANA | OPENAI …
target_model VARCHAR(255)  what gets sent to provider
model_type   VARCHAR(20)   text | image
priority     INTEGER       higher wins when multiple rules match
created_at   TIMESTAMPTZ
```

### `request_logs`
Append-only audit trail for text/embedding requests. Written async.
```
id                VARCHAR(36)   PK
tenant_id         VARCHAR(36)   INDEX
api_key_id        VARCHAR(36)
model_alias       VARCHAR(255)
resolved_model    VARCHAR(255)
provider          VARCHAR(50)
prompt_tokens     INTEGER
completion_tokens INTEGER
latency_ms        BIGINT
status            VARCHAR(20)   SUCCESS | FAILED | BLOCKED
block_reason      VARCHAR(50)   SECRET_DETECTED | null (set when status=BLOCKED)
created_at        TIMESTAMPTZ   INDEX
```

### `image_jobs`
State machine for async image generation.
```
id               VARCHAR(36)    PK (returned to client as job_id)
tenant_id        VARCHAR(36)    INDEX
api_key_id       VARCHAR(36)
status           VARCHAR(20)    INDEX  PENDING→PROCESSING→COMPLETED|FAILED|CANCELLED
provider         VARCHAR(50)
model_alias      VARCHAR(255)
provider_job_id  VARCHAR(255)   ID returned by the image provider on submit
prompt           TEXT
params_json      TEXT           size, quality, style, n as JSON blob
image_urls_json  TEXT           JSON array of URLs on completion
error_message    TEXT
webhook_url      VARCHAR(2048)  optional push destination instead of polling
submitted_at     TIMESTAMPTZ    INDEX
updated_at       TIMESTAMPTZ
completed_at     TIMESTAMPTZ
```

**Image job lifecycle:**
```
POST /v1/images/generations → PENDING
       │
       └─ @Async dispatch ──► PROCESSING ──► COMPLETED
                                    │
                             @Scheduled reaper (stale check every 60s)
                                    └──► FAILED (on TTL or provider error)

DELETE /v1/images/jobs/{id} → CANCELLED  (only from PENDING)
```

---

## API Endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/v1/chat/completions` | API key | Chat (stream=false) or SSE stream (stream=true) |
| POST | `/v1/embeddings` | API key | Generate embeddings |
| GET | `/v1/models` | API key | List registered model aliases |
| POST | `/v1/images/generations` | API key | Submit async image job → 202 + job_id |
| GET | `/v1/images/jobs/{jobId}` | API key | Poll job status |
| DELETE | `/v1/images/jobs/{jobId}` | API key | Cancel PENDING job |
| GET | `/admin/tenants` | ADMIN key | List tenants |
| GET | `/admin/tenants/{id}/api-keys` | ADMIN key | List API keys |
| POST | `/admin/tenants/{id}/api-keys` | ADMIN key | Create API key |
| DELETE | `/admin/api-keys/{keyId}` | ADMIN key | Revoke API key |
| GET | `/admin/routes` | ADMIN key | List route rules |
| POST | `/admin/routes` | ADMIN key | Create route rule |
| GET | `/swagger-ui.html` | none | Swagger UI |
| GET | `/api-docs` | none | OpenAPI JSON |

---

## Configuration (`application.yml`)

Key prefixes:
- `aigateway.provider.litellm.*` — base-url, api-key, timeout-ms
- `aigateway.provider.nanobanana.*` — base-url, api-key, timeout-ms
- `aigateway.routing.default-text-provider` — fallback when no route rule matches
- `aigateway.routing.default-image-provider`
- `aigateway.security.safety.lakera.enabled` — activates LakeraGuardCheck bean
- `aigateway.security.safety.presidio.enabled` — activates PresidioCheck bean
- `aigateway.security.safety.trufflehog.enabled` — activates TruffleHogCheck bean
- `aigateway.image.reaper-interval-ms` — how often stale job sweep runs (default 60000)

---

## Adding a New Provider

**Text provider:**
1. Create `provider/mynewprovider/` with `Adapter`, `Properties`, `RequestMapper`, `ResponseMapper`
2. `Adapter` implements `ProviderPort`
3. Add `Properties` `@ConfigurationProperties` prefix
4. Add a named `WebClient` bean in `WebClientConfig`
5. Add the enum value to `Provider`
6. Add route rules in DB pointing `provider = MYNEWPROVIDER`

**Image provider:**
Same steps, implement `ImageProviderPort` instead of `ProviderPort`.

---

## Starting dependencies
```bash
cp .env.example .env    # fill in API keys — one file read by both Docker Compose and Spring Boot
cd configuration_files && docker compose up -d && cd ..
# Starts: PostgreSQL :5488, LiteLLM :4100, Redis :6399
```

**TruffleHog CLI** must also be installed when running with `secret-scanning.mode=cli` (the default):
```bash
brew install trufflehog          # macOS
# or: curl -sSfL https://raw.githubusercontent.com/trufflesecurity/trufflehog/main/scripts/install.sh | sh -s -- -b /usr/local/bin
```
Switch to `mode: local` in `application.yml` to run without the binary (uses built-in regex patterns).

## Running the app
```bash
mvn spring-boot:run     # .env at project root loaded automatically via spring-dotenv
# Swagger: http://localhost:8080/swagger-ui.html
```

## Test Profile
Tests use `application-test.yml` which swaps PostgreSQL for H2 in-memory, disables Flyway, and excludes Redis auto-configuration.
```bash
mvn test -Dspring.profiles.active=test
```

## Testing standards

### Two mandatory layers
**Layer 1 — Unit tests** (`@ExtendWith(MockitoExtension.class)`)
- Every `@Service` class has a dedicated `*Test.java` in the same package under `src/test/`
- Every `public` method needs a test: happy path + each distinct failure branch (each `throw`, each `if` path)
- Routing, pipeline, and filter logic gets unit tests here too

**Layer 2 — Controller slice tests** (`@WebMvcTest`)
- Every `@RestController` has a dedicated `*Test.java`
- Minimum three cases per endpoint: happy path (correct status + key response fields), missing auth (401), invalid input (400)
- Mock the service layer — don't test business logic here

### Rules
- After any method signature change, grep `src/test/` and update all call sites before reporting done
- Never merge code that breaks `mvn test-compile`
- New endpoints and new service methods require tests in the same PR — no exceptions

## Swagger / OpenAPI standards
Update `@Operation`, `@ApiResponse`, and `@Content`/`@Schema` annotations whenever **any** of these change:

| Trigger | What to update |
|---|---|
| New endpoint | Add `@Operation`, all expected `@ApiResponse` codes, `@Content(schema)` on every response with a body |
| New/changed request field | Update `@Schema` on the request DTO |
| New/changed response field | Update `@Schema` on the response DTO |
| New or changed error response | Add/update `@ApiResponse` with `content = @Content(schema = @Schema(implementation = YourErrorDto.class))` — never leave error responses as plain text descriptions if they have a body |
| Changed status code | Update the `responseCode` on the affected `@ApiResponse` |

**Rule:** every `@ApiResponse` that returns a body must have `content = @Content(schema = @Schema(implementation = ...))`.
Create a dedicated response DTO in `api/dto/response/` if the error shape is non-trivial (has fields beyond `status` + `title`).
Plain-text `description`-only entries are acceptable only for responses with empty bodies (e.g. 204, 401 with no body).

## Logging standards
Every non-trivial class must have `@Slf4j` and log at the appropriate level:

| Event | Level |
|---|---|
| Request received at controller | INFO |
| Auth success / rejection | INFO / WARN |
| Routing decision | INFO |
| Outbound provider call start `→` | INFO |
| Outbound provider call response `←` | INFO |
| Provider HTTP error | ERROR |
| Resource created / revoked | INFO |
| Job state transitions | INFO |
| Access denied / not found | WARN |
| Async task start | INFO |
| Reaper sweep (only when stale jobs exist) | INFO |
| Debug internals (list counts, cache hits) | DEBUG |

Log format (set in `application.yml`):
```
%d{yyyy-MM-dd HH:mm:ss} - %-5level - [%X{X-Correlation-Id}] - %logger{36} - %msg%n
```
Correlation ID is propagated to `@Async` threads via `MdcTaskDecorator` on both `imageJobExecutor` and `providerCallExecutor`.
