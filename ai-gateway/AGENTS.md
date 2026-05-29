# AI Agent Reference — AI Gateway

This file helps AI agents (Codex, Devin, etc.) understand the project before making changes.
Read CLAUDE.md first for the full package structure and DB schema.

## Project in one sentence
A Java 21 / Spring Boot 3.3.5 AI Gateway that exposes an OpenAI-compatible REST API and routes
requests to backend providers (LiteLLM for text, Nanobanana for images) via internal adapter interfaces.

## External binary dependency
**TruffleHog CLI** is required when `secret-scanning.mode=cli` (the default). The app performs a
`@PostConstruct` check at startup and will refuse to start if the binary is not found on PATH (or at
the path set in `secret-scanning.cli-path`). Switch to `mode: local` in `application.yml` to run
without the binary using built-in regex patterns only.

**Both scanners run simultaneously when `mode=cli`.** `LocalRegexSecretScanner` is always active (catches
generic patterns like `password=…` that TruffleHog CLI has no detector for). `CliTruffleHogClient` is
added on top when `mode=cli` to catch structured/verified secrets. Never make them mutually exclusive again.

## What this is NOT
- Not a LiteLLM wrapper — LiteLLM is one internal adapter, not the public API surface.
- Not a Spring WebFlux app — we use Spring MVC with SseEmitter/Flux only for streaming.
- Not a monolith that calls providers directly from controllers — all provider calls go through `ProviderPort` or `ImageProviderPort`.

## Key invariants — do not break these

1. **Domain layer has zero framework imports.** `domain/model/`, `domain/port/`, and `domain/service/`
   must not import Spring, JPA, or Jackson annotations. Framework concerns live in the layers above.

2. **API keys are never stored in plain text.** Always SHA-256 hash before persisting or querying.
   See `ApiKeyAuthFilter.sha256()`.

3. **Image generation is always async.** `POST /v1/images/generations` must return 202 immediately.
   Never block the HTTP thread waiting for image completion.

4. **Audit logging is always async.** `RequestAuditLogger.log()` is `@Async` — never call it
   synchronously in the request path.

5. **Safety checks are opt-in per environment.** The three safety check beans
   (`LakeraGuardCheck`, `TruffleHogCheck`, `PresidioCheck`) are `@ConditionalOnProperty`.
   Do not make them unconditional. `TruffleHogCheck` is driven by `aigateway.security.secret-scanning.enabled`
   (not the old `safety.trufflehog.enabled` key, which is now unused).

6. **Route rules drive provider selection.** Do not hard-code provider choices in services.
   Resolution always goes through `RoutingStrategy`.

## Where things live

| I want to... | Look here |
|---|---|
| Change what a client sends/receives | `api/dto/request/` or `api/dto/response/` |
| Change routing logic | `routing/ConfigDrivenRouter` + `route_rules` table |
| Add a new text provider | New package under `provider/`, implement `ProviderPort` |
| Add a new image provider | New package under `provider/image/`, implement `ImageProviderPort` |
| Change image job lifecycle | `domain/service/ImageGenerationService` |
| Change auth logic | `security/filter/ApiKeyAuthFilter` |
| Add a safety check | Implement `SafetyCheck`, annotate with `@ConditionalOnProperty` |
| Change secret scanning backend | Implement `TruffleHogClient` in `security/scanner/trufflehog/`, register in `SecretScannerConfig` |
| Add a DB column | Add Flyway migration in `db/migration/`, update entity + repository |

## Running tests
```bash
./mvnw test -Dspring.profiles.active=test
```
Tests use H2 in-memory. Flyway is disabled in the test profile. No real providers are called.

## Conventions
- Use records for DTOs and value objects; Lombok `@Value @Builder @With` for mutable-ish domain models.
- New endpoints need `@Operation`, `@ApiResponse`, and `@Tag` annotations — Swagger is live from day one.
- **Swagger must be updated whenever**: a new endpoint is added, a status code changes, a request/response field changes, or an error response body changes. Every `@ApiResponse` that returns a body must have `content = @Content(schema = @Schema(implementation = YourDto.class))` — never leave it as a plain description string. Create a dedicated DTO in `api/dto/response/` for non-trivial error shapes. See the "Swagger / OpenAPI standards" section in `CLAUDE.md`.
- Every new service method needs a corresponding test in `src/test/`.
- No comments explaining what code does. Only comment the *why* when it is non-obvious.
- **Every non-trivial class must have `@Slf4j` and log key lifecycle events.** See the Logging standards section in `CLAUDE.md` for levels. Controllers log request entry (INFO). Services log state transitions and completions (INFO). Provider adapters log outbound calls with `→`/`←` arrows and latency (INFO). Errors and access-denied cases log at WARN/ERROR. Never add a class without logging.
- **After any method signature change**, grep `src/test/` for all call sites and update them before declaring the task done.
- **Every new `@Service` method needs a Layer 1 unit test. Every new `@RestController` endpoint needs a Layer 2 `@WebMvcTest` case.** See Testing standards in `CLAUDE.md` for the full rules. Tests ship in the same change as the code — never after.
