# Project Issue Backlog

This file is a GitHub-issue-ready planning backlog. It records one parent issue and phase sub-issues for the implementation plan. Create separate tracker issues from these entries when the project begins using an issue tracker, then replace the placeholder relationships with real issue links/IDs.

## Parent issue — Build the read-only Android Gmail prototype

**Type:** Epic / parent issue  
**Priority:** Initial project milestone

### Description

Deliver the first useful Email Manager prototype as a native Android app written in Kotlin. The prototype should connect one Gmail account through Google's supported authorization flow and display a bounded set of messages without modifying Gmail. It should establish safe local data handling and an app-owned follow-up workflow while keeping the core experience on-device.

No separately deployed backend or third-party push notification service is assumed. Notifications are not required for this prototype. If a future requirement cannot be met on-device, document the rationale and discuss the backend technology stack before implementing server-side functionality.

The project should be developed in phases, using synthetic data for UI and tests and a dedicated test account for Gmail integration. Do not commit credentials, tokens, or personal email.

### Acceptance criteria

- [ ] The Android app remains Kotlin-based and builds from documented setup instructions.
- [ ] A user can authorize one Gmail account and view a bounded set of messages using read-only Gmail access.
- [ ] The prototype does not send, delete, archive, or otherwise modify Gmail messages or labels.
- [ ] The app can mark a message for follow-up using app-owned state that is clearly distinct from Gmail labels.
- [ ] Local caching, retention, disconnect, and cache-clearing behavior are documented and tested.
- [ ] Gmail message data and account identifiers are handled without cross-account collisions.
- [ ] Email content is treated as untrusted input, and app permissions/data handling are documented.
- [ ] No credentials, tokens, secrets, or real personal email are committed to the repository.
- [ ] Tests and accessibility checks cover the key user flows before private beta distribution.
- [ ] Additional backend, notification, provider, and desktop work is proposed only after validating a concrete need.

### Sub-issues

- [ ] Phase 0 — Align scope and establish the baseline
- [ ] Phase 1 — UX and app shell with synthetic data
- [ ] Phase 2 — Architecture and domain foundation
- [ ] Phase 3 — Google authorization and read-only Gmail access
- [ ] Phase 4 — Local cache, sync, and privacy controls
- [ ] Phase 5 — Important-message workflow and prototype completion
- [ ] Phase 6 — Quality, accessibility, and private beta readiness
- [ ] Phase 7 — Evaluate next features

---

## Sub-issue — Phase 0: Align scope and establish the baseline

**Parent:** Build the read-only Android Gmail prototype

### Description

Confirm the first milestone's boundaries, record the current Android build baseline, establish repository hygiene, and capture initial product decisions before implementing Gmail integration.

### Acceptance criteria

- [ ] The MVP scope is documented: Kotlin Android, one-account read-only Gmail access, bounded message display, and no Gmail write operations.
- [ ] Notifications and a separately deployed backend are explicitly out of the initial milestone unless later justified.
- [ ] Build and test commands are documented, and baseline results or blockers are recorded.
- [ ] Environment files, local credentials, signing material, and machine-specific configuration are excluded from Git; a safe `.env.example` remains possible.
- [ ] Repository status is checked and existing user changes are not overwritten.
- [ ] Initial message fields, sync window/pagination expectations, and cache policy questions are listed for resolution.
- [ ] A license decision is recorded as required before public contributions or redistribution.
- [ ] No real personal email, credentials, or tokens are committed.

---

## Sub-issue — Phase 1: UX and app shell with synthetic data

**Parent:** Build the read-only Android Gmail prototype

**Implementation status:** Implemented in the Android starter UI; see `EmailManager/app/src/main/java/com/example/emailmanager/MainActivity.kt` and `EmailManager/app/src/main/res/layout/activity_main.xml`. Build/test execution remains blocked in this environment because the Gradle distribution cannot be downloaded.

### Description

Build and validate the core screens using synthetic messages, before connecting Google authorization or real Gmail data. Confirm the meaning of an app-owned follow-up marker and provide accessible loading, empty, offline, and error states.

### Acceptance criteria

- [x] Inbox, message detail, account/connect, and settings/privacy flows are represented.
- [x] Screens use synthetic fixtures only and include empty, offline, and error preview states. The static preview represents the initial screen; no network loading is implemented in this phase.
- [x] Follow-up is explicitly app-owned and is not represented as a Gmail label mutation.
- [x] Unread and follow-up states are communicated with text, not color alone.
- [x] Core screens use scalable text, accessible control descriptions, focusable message cards, and 48dp minimum navigation/action targets.
- [x] Navigation and fixture follow-up behavior have focused unit tests; Android runtime accessibility testing remains a manual follow-up.

---

## Sub-issue — Phase 2: Architecture and domain foundation

**Parent:** Build the read-only Android Gmail prototype

**Implementation status:** Implemented with app-owned domain models, a read-oriented repository contract, and an in-memory fake data source. The existing prototype UI now reads and updates messages through the repository boundary. Gradle test execution is blocked in this environment because the wrapper distribution is unavailable offline.

### Description

Introduce a small, testable boundary between presentation, application/domain behavior, and data access. Define app-owned models and repository contracts so screens can use fakes and Gmail-specific response types do not leak into the UI.

### Acceptance criteria

- [x] App-owned account, message, and sync-state models are defined for current prototype needs.
- [x] Message identity is scoped to an account.
- [x] The MVP repository contract covers accounts, messages, sync state, refresh, and app-owned follow-up updates. Pagination/disconnect operations are deferred until their implementations are needed.
- [x] Gmail SDK/API types are not used as presentation/domain models.
- [x] A fake repository supplies deterministic synthetic messages for development/tests.
- [x] Loading, ready, offline, and recoverable failure states have domain representations; UI previews remain fixture-driven, with real loading/sync behavior deferred to the integration phase.
- [x] No backend, speculative Gradle modules, or new framework dependencies were introduced.
- [x] Repository tests cover fixtures, account scoping, follow-up updates, and refresh outcomes.

---

## Sub-issue — Phase 3: Google authorization and read-only Gmail access

**Parent:** Build the read-only Android Gmail prototype

**Implementation status:** Implemented a Google Identity `AuthorizationClient` flow, Gmail read-only REST adapter, and in-memory Gmail repository. Real-account validation still requires the user's Google Cloud OAuth setup and an Android device/emulator; restricted-scope verification must be reviewed before public distribution.

### Description

Research current Google requirements and implement authorization plus the minimum Gmail API reads needed to display messages for one dedicated test account. Handle cancellation, revocation, pagination, and API errors while keeping the integration strictly read-only.

### Acceptance criteria

- [x] Current Android authorization guidance and applicable Gmail scope/verification requirements are researched and documented in `docs/GMAIL_SETUP.md`.
- [x] The app uses Google's supported `AuthorizationClient` flow and never asks for a Google password.
- [x] Requested scopes are documented: Gmail read-only plus identity scopes to identify the selected account.
- [x] No client secret, access token, or OAuth credential is committed or embedded in the Android binary.
- [x] The user can launch authorization, cancel, receive authorization/API errors, clear cached token on disconnect, and disconnect the in-memory account.
- [x] Gmail REST responses are mapped into app-owned message models.
- [x] The initial request is bounded to 25 recent messages; Gmail API page tokens are not yet exposed, so follow-on pagination is deferred.
- [x] Gmail adapter code uses only HTTP GET requests.
- [x] Unit tests cover message mapping, bounds, account identity response parsing, and safe errors; real-account integration validation remains pending Google Cloud setup and device testing.

---

## Sub-issue — Phase 4: Local cache, sync, and privacy controls

**Parent:** Build the read-only Android Gmail prototype

**Implementation status:** Implemented a bounded on-device SQLite cache with 30-day expiry, separate sync metadata, backup exclusions, and settings controls for clearing cache/disconnecting. Runtime database and device behavior still require Android instrumentation testing.

### Description

Add local persistence only after defining exactly what email data is cached, for how long, and how the user can clear it. Implement cache-aware reads and refresh behavior, secure account lifecycle handling, and offline/error states.

### Acceptance criteria

- [x] Cached fields/content, 30-day retention, freshness behavior, and clear-cache semantics are documented in `docs/CACHE_POLICY.md`.
- [x] Data storage uses account-scoped message keys and a versioned SQLite schema.
- [x] Cached data is read before network refresh; last successful sync is stored separately, including when the inbox is empty.
- [x] Failed refresh leaves the previous cache intact and the UI labels it as cached/stale.
- [x] Tokens remain in memory and are not logged or persisted.
- [x] Disconnect and clear-cache actions delete app-local data and do not issue Gmail write requests; both actions require confirmation.
- [x] Cloud backup and device-transfer rules exclude the cache database and its SQLite sidecar files.
- [x] Instrumentation tests cover cache replacement, follow-up preservation, account-specific clear, and sync timestamp. Failed-refresh/restart/device tests remain to be run on Android.

---

## Sub-issue — Phase 5: Important-message workflow and prototype completion

**Parent:** Build the read-only Android Gmail prototype

### Description

Complete the primary organization flow by letting users mark messages for follow-up in app-owned state, find those messages later, and open their details safely. Validate end-to-end behavior against the read-only and privacy boundaries.

### Acceptance criteria

- [ ] Users can save and un-save a message for follow-up without changing Gmail.
- [ ] Follow-up state is account-scoped and persists according to the documented storage policy.
- [ ] The follow-up list has predictable ordering and enough context to identify messages.
- [ ] Message detail safely handles untrusted email content and does not execute active content.
- [ ] Empty, stale, offline, revoked-access, rate-limit, and retry states are actionable and understandable.
- [ ] Acceptance flow passes: connect, read, open detail, mark, find later, unmark, clear cache/disconnect.
- [ ] Testing confirms Gmail remains unchanged throughout the workflow.

---

## Sub-issue — Phase 6: Quality, accessibility, and private beta readiness

**Parent:** Build the read-only Android Gmail prototype

### Description

Raise the prototype to a quality level suitable for limited testing. Improve automated coverage, accessibility, privacy/security documentation, build checks, and open-source release readiness.

### Acceptance criteria

- [ ] Unit tests cover domain rules, mapping, account isolation, pagination, and sync transitions.
- [ ] Repository tests cover cache-first reads and refresh failures.
- [ ] UI/instrumented tests cover primary message and follow-up flows where practical.
- [ ] CI runs Android build, unit tests, and lint/format checks, or documented blockers are tracked.
- [ ] TalkBack, large text, contrast, touch targets, and varied screen sizes are checked.
- [ ] Logs and crash reporting exclude credentials, tokens, and email content.
- [ ] A plain-language privacy notice explains Gmail access, local caching, retention, clearing, and disconnect.
- [ ] License, contribution guidance, and security reporting are ready before public contribution/release.
- [ ] Private testing uses dedicated accounts and avoids collecting message content in feedback.

---

## Sub-issue — Phase 7: Evaluate next features

**Parent:** Build the read-only Android Gmail prototype

### Description

Use observed prototype behavior and user feedback to choose the next milestone. Evaluate additional accounts, app-managed notifications, search, write actions, providers, backend, or desktop independently instead of committing to them in advance.

### Acceptance criteria

- [ ] Feedback identifies concrete problems or unmet needs in the validated workflow.
- [ ] The next feature has user value, scope, dependencies, and testable acceptance criteria.
- [ ] Gmail scope and privacy impacts are documented before adding access or processing.
- [ ] Any notification proposal explains Android scheduling, timing limits, permissions, and battery/privacy impact; it does not assume third-party push.
- [ ] Any backend proposal explains why on-device operation is insufficient, what data leaves the device, operational/security costs, and alternatives.
- [ ] Backend technology is discussed and agreed before server-side implementation begins.
- [ ] Desktop/provider expansion is justified by user needs and includes separate authentication/platform considerations.
