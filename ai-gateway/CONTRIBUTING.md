# Contributing to AI Gateway

## Prerequisites
- Java 17 or higher
- Maven 3.9+
- Docker + Docker Compose
- [TruffleHog](https://github.com/trufflesecurity/trufflehog) CLI (required when `secret-scanning.mode=cli`)

```bash
# macOS
brew install trufflehog

# Linux / direct install
curl -sSfL https://raw.githubusercontent.com/trufflesecurity/trufflehog/main/scripts/install.sh | sh -s -- -b /usr/local/bin

# verify
trufflehog --version
```

> If TruffleHog is not installed and `secret-scanning.mode=cli` (the default), the app will refuse
> to start. Switch to `mode: local` in `application.yml` to use the built-in regex fallback instead.

## Local setup

```bash
# 1. Create your .env from the template and fill in API keys
cp .env.example .env

# 2. Start dependencies (PostgreSQL on :5488, LiteLLM on :4100)
cd configuration_files && docker compose up -d && cd ..

# 3. Run the app — .env is loaded automatically via spring-dotenv
mvn spring-boot:run

# Swagger UI
open http://localhost:8080/swagger-ui.html
```

## Running tests

```bash
# Unit + slice tests (H2, no real providers needed)
./mvnw test -Dspring.profiles.active=test

# Single test class
./mvnw test -Dtest=ChatServiceTest -Dspring.profiles.active=test
```

## Branch strategy

| Branch | Purpose |
|---|---|
| `main` | Production-ready code only |
| `develop` | Integration branch — PRs merge here first |
| `feature/<short-description>` | New features |
| `fix/<short-description>` | Bug fixes |
| `chore/<short-description>` | Non-functional changes (deps, config, docs) |

## Commit messages

Follow [Conventional Commits](https://www.conventionalcommits.org/):

```
<type>(<scope>): <short summary>

[optional body]
```

**Types:** `feat`, `fix`, `chore`, `docs`, `test`, `refactor`
**Scopes:** `chat`, `image`, `routing`, `security`, `persistence`, `provider`

Examples:
```
feat(image): add webhook callback on job completion
fix(security): handle expired api key edge case in filter
chore(deps): upgrade springdoc to 2.7.0
```

## Pull request checklist

- [ ] **Layer 1:** Unit test added for every new/changed `@Service` method (happy path + each failure branch)
- [ ] **Layer 2:** `@WebMvcTest` case added for every new/changed endpoint (200/201/202, 400, 401 minimum)
- [ ] Test compilation verified (`mvn test-compile`) — especially after any method signature change
- [ ] No new `@SuppressWarnings` without a comment explaining why
- [ ] Swagger annotations updated for **any** of: new endpoint, changed status code, changed request/response field, new error shape, changed error description. Use `@Content(schema = @Schema(implementation = ...))` on every non-200 `@ApiResponse` that has a body — not just plain text descriptions.
- [ ] Flyway migration added if schema changed (never modify existing migrations)
- [ ] `CLAUDE.md` updated if package structure or DB schema changed
- [ ] No secrets, API keys, or `.env` files committed
- [ ] Every new class has `@Slf4j` and logs key lifecycle events per the logging standards in `CLAUDE.md`

## Testing layers

| Layer | Annotation | Purpose | What to mock |
|---|---|---|---|
| Unit | `@ExtendWith(MockitoExtension.class)` | Business logic, branches, error paths | All collaborators |
| Controller slice | `@WebMvcTest(XController.class)` | HTTP contract (status, JSON shape, auth) | Service layer (`@MockBean`) |

**Rules:**
- One test class per production class, same package, `src/test/`
- Every `public` service method: happy path + each `throw`/`if` branch
- Every endpoint: correct status code, missing auth (401), invalid input (400)
- Tests ship in the same PR as the code — never retrofitted later

## Architecture rules

These mirror the invariants in `AGENTS.md` — both humans and AI agents must follow them.

**Domain layer stays clean.**
`domain/model/`, `domain/port/`, `domain/service/` must not import Spring, JPA, or Jackson.
If you need framework behaviour in these classes, you're putting logic in the wrong layer.

**New providers go in `provider/`.**
Implement `ProviderPort` (text) or `ImageProviderPort` (image). Never call provider HTTP APIs
directly from a service or controller.

**New DB columns need a Flyway migration.**
Never use `ddl-auto: update` outside local dev. Write a `V{N}__description.sql` file.
Migrations are append-only — never edit a migration that has already run in any environment.

**API keys are hashed before storage.**
SHA-256. See `ApiKeyAuthFilter`. Do not log, return, or store raw key values anywhere.

**Image jobs are async.**
`POST /v1/images/generations` returns 202 immediately. Provider calls happen in `imageJobExecutor`.

## Code style

- Java 21 features are encouraged: records, sealed classes, pattern matching, text blocks.
- Lombok: use `@Value @Builder @With` for domain models, `@Getter @Setter @Builder` for JPA entities.
- DTOs: use Java records.
- No Javadoc on obvious methods. Only comment the *why*, never the *what*.
- No utility classes with static methods — prefer injectable Spring components.

## Adding a safety check (Lakera / Presidio)

1. Implement `SafetyCheck` in `security/pipeline/`
2. Annotate with `@Component` and `@ConditionalOnProperty` so it only activates when configured
3. Set `order()` — Lakera=10, TruffleHog=20, Presidio=30 (lower runs first)
4. Override `blockReason()` to return a specific string (e.g. `"PROMPT_INJECTION"`)
5. Add the toggle to `application.yml` under `aigateway.security.safety.*`
6. Write a unit test in `security/pipeline/`

## Extending secret scanning (TruffleHog)

Secret scanning runs via `TruffleHogCheck` → `SecurityPipelineService` → `SecretScanner` → `List<TruffleHogClient>`.
`SecretScanner` runs **all registered** `TruffleHogClient` beans and merges their violations.

| Mode | Active clients | Notes |
|---|---|---|
| `local` (default) | `LocalRegexSecretScanner` only | No binary required |
| `cli` | `LocalRegexSecretScanner` + `CliTruffleHogClient` | Both run simultaneously. Regex catches generic patterns (e.g. `password=…`) that TruffleHog CLI has no detector for; CLI catches structured/verified secrets with higher precision. |

To add a new backend (e.g. TruffleHog Enterprise HTTP API):
1. Implement `TruffleHogClient` in `security/scanner/trufflehog/`
2. Register it as a `@Bean` in `SecretScannerConfig` behind a new `@ConditionalOnProperty` mode value
3. Add the corresponding `mode` value and any new config keys to `SecretScannerProperties` and `application.yml`

## Adding a new provider

1. Create `provider/<name>/` (text) or `provider/image/<name>/` (image)
2. Implement `ProviderPort` or `ImageProviderPort`
3. Add `@ConfigurationProperties` class and corresponding `application.yml` block
4. Register a named `WebClient` bean in `WebClientConfig`
5. Add the enum value to `Provider`
6. Insert route rules in DB pointing to the new provider
