# Proposed Folder Structure

This document proposes an incremental structure for the Email Manager repository. It is based on the current Android-first plan: Kotlin remains the mobile language, the first milestone is a read-only Gmail prototype, notifications are app-triggered, and no separate backend is assumed.

The current repository has an Android Gradle project under `EmailManager/`, with a basic `app` module. The structure below is a target, not a requirement to create every directory immediately. Add folders and modules only when the corresponding feature is implemented.

## Current repository

```text
Email-Manager-Opensource-Project/
├── README.md
├── docs/
│   ├── FOLDER_STRUCTURE.md
│   └── PROJECT_PLAN.md
└── EmailManager/
    ├── app/
    │   └── src/
    │       ├── main/
    │       │   ├── java/com/example/emailmanager/
    │       │   └── res/
    │       ├── test/
    │       └── androidTest/
    ├── gradle/
    ├── build.gradle.kts
    ├── settings.gradle.kts
    └── gradlew
```

## Recommended structure for the first Android prototype

Keep the initial app in the existing `app` module. Use feature-oriented packages at the top level and separate app/domain/data concerns inside only where there is useful logic. This keeps the project understandable while preventing Gmail API and persistence details from leaking into screens.

```text
Email-Manager-Opensource-Project/
├── .gitignore                         # Repository-wide ignores, if added at root
├── README.md
├── docs/
│   ├── FOLDER_STRUCTURE.md
│   └── PROJECT_PLAN.md
└── EmailManager/
    ├── app/
    │   ├── src/
    │   │   ├── main/
    │   │   │   ├── AndroidManifest.xml
    │   │   │   ├── java/<project-package>/
    │   │   │   │   ├── EmailManagerApp.kt       # Add only if app-level setup is needed
    │   │   │   │   ├── app/                      # App navigation and dependency wiring
    │    │   │   │   ├── core/
    │   │   │   │   │   ├── common/              # Shared result/state/formatting helpers
    │   │   │   │   │   ├── database/            # Local database setup and migrations
    │   │   │   │   │   ├── network/             # HTTP/API setup if required
    │   │   │   │   │   └── security/            # Secure token-storage boundary
    │   │   │   │   ├── data/
    │   │   │   │   │   ├── account/             # Account repository implementation
    │   │   │   │   │   ├── gmail/               # Gmail API adapter and DTO mapping
    │   │   │   │   │   ├── local/               # Database entities/DAOs/mappers
    │   │   │   │   │   └── repository/          # Repository implementations
    │   │   │   │   ├── domain/
    │   │   │   │   │   ├── model/               # App-owned account/message models
    │   │   │   │   │   ├── repository/          # Repository interfaces
    │   │   │   │   │   └── usecase/             # Refresh, observe, and read use cases
    │   │   │   ├── feature/
    │   │   │   │   ├── account/                 # Connect/disconnect and account state
    │   │   │   │   ├── inbox/                   # Message list and read-only detail
    │   │   │   │   └── settings/                # Cache clearing and app settings
    │   │   │   └── notification/                # App-managed notification logic (later)
    │   │   └── res/
    │   │       ├── drawable/
    │   │       ├── layout/
    │   │       ├── values/
    │   │       └── ...
    │   ├── test/                                 # Local unit tests
    │   └── androidTest/                          # Android/device integration tests
    ├── gradle/
    ├── app/build.gradle.kts
    ├── build.gradle.kts
    ├── gradle.properties
    ├── settings.gradle.kts
    └── gradlew
```

> The package tree above is conceptual. Use the actual package name configured in `namespace`/`applicationId`, not the placeholder `<project-package>`. The current scaffold uses `com.example.emailmanager`; replace it with a project-owned package before a public release.

## Responsibilities and boundaries

### `app/`

Application startup, navigation, and dependency wiring. Keep Gmail requests and database queries out of activity/screen code. Avoid adding a dependency-injection framework until manual wiring becomes cumbersome.

### `core/`

Small cross-feature foundations used by multiple parts of the app. Do not turn `core` into a dumping ground; keep feature-specific logic in its feature package. A `network` package is optional if the selected Gmail client library owns networking setup.

### `domain/`

Provider-independent models, repository interfaces, and useful application use cases. For example, `Message` should express the fields the UI/product needs, not expose a Gmail SDK response type. Keep this layer free of Android UI and Gmail API details where practical.

### `data/`

Implementations that retrieve, map, and persist data. Keep Gmail API DTOs and API-specific behavior in `data/gmail`; keep the local database schema and queries in `data/local` (or `core/database` for shared database setup). Scope message IDs by account because separate Gmail accounts may contain overlapping identifiers.

### `feature/`

User-facing screens and their presentation state, grouped by product feature. Each feature should depend on domain abstractions rather than constructing Gmail API calls directly. Follow the existing XML/AppCompat approach consistently for the prototype; a later UI toolkit change should be a deliberate decision.

### `notification/`

A future app-managed Android notification feature. This package should contain notification policy/scheduling and user-facing notification behavior, not a third-party push service. It is not part of the first milestone. Background execution on Android is best-effort and subject to OS restrictions; define timing expectations before implementing it.

## Test placement

Keep tests close to the code's module and test type:

- `app/src/test/`: fast JVM tests for domain rules, mappers, repository behavior, and presentation logic that can run without Android framework dependencies.
- `app/src/androidTest/`: tests that need Android framework behavior, database/device integration, or end-to-end UI interaction.
- Use synthetic message fixtures. Never commit real email, OAuth tokens, refresh tokens, or account credentials.

A future multi-module setup can give domain/data their own `src/test` folders, but one module is adequate while the app is small.

## Optional structure after the prototype

Only split into Gradle modules when code ownership, build time, or tests justify the extra configuration. A possible future arrangement is:

```text
EmailManager/
├── app/                 # Android application, screens, navigation, app wiring
├── core/domain/         # Provider-independent models and interfaces
├── core/data/           # Repository implementations and local persistence
├── core/testing/        # Shared fake repositories and test fixtures, if useful
└── settings.gradle.kts
```

Do not add a backend module, desktop module, or second-provider integration just to reserve names. If a real feature requires one, document its responsibility and data/security boundary first.

## Configuration and secrets

- Keep local-only configuration and environment files out of Git. The existing Android `.gitignore` should ignore `.env`, `.env.*`, and `*.env` while allowing a safe `.env.example` if one is useful.
- Do not place secrets in Android resources, source code, committed Gradle properties, or client binaries. Mobile applications cannot securely hide a shared client secret.
- Keep OAuth client configuration appropriate to Google's Android authorization guidance. Store user tokens using platform-appropriate secure storage and never log them.
- If configuration documentation is needed, commit placeholders only, such as `CLIENT_ID=replace-with-your-own-development-value`; never put valid credentials in an example.
- If a root `.gitignore` is later introduced, put repository-wide environment-file rules there and retain module-specific Android build ignores as needed.

## Implementation order

1. Retain the current generated project structure while building a fixture-based UI prototype.
2. Add `domain/model` and repository interfaces when the first real app behavior needs stable app-owned types.
3. Add the Gmail adapter under `data/gmail` for the read-only integration; map API responses into domain models.
4. Add a local persistence layer only when cache/offline requirements are defined; document cache retention and clearing.
5. Add account and settings features for authorization state, disconnect, and cache clearing.
6. Add `notification/` only after the core prototype works and notification timing/permissions are decided.
7. Consider Gradle module separation only after the package boundaries are used and the project has a clear reason to split.

The structure should evolve with the product. Prefer a small, understandable app over empty packages and speculative infrastructure.
