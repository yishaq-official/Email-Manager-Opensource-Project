# Implementation Plan

This plan breaks the Email Manager roadmap into deliverable phases and activities. It assumes the existing Kotlin Android project remains the mobile foundation, the first milestone is a **read-only Gmail prototype**, app notifications are a possible later feature, and a separately deployed backend is not part of the plan unless a validated requirement makes one necessary.

The phases are intentionally sequential around Gmail access and security, while design, documentation, and test preparation can happen in parallel. Do not build every planned layer up front: each phase should produce a usable, verifiable result before expanding scope.

## Project-wide delivery practices

Apply these practices throughout every phase:

- Keep changes focused and small; use pull requests or reviewable commits when collaborating.
- Never commit credentials, tokens, personal email, or production data. Use synthetic fixtures and a dedicated test account.
- Add or update tests with meaningful behavior changes.
- Keep the app buildable at each milestone and document setup/configuration changes.
- Treat email content, links, and attachments as untrusted input.
- Review permission scope, data storage, privacy impact, and accessibility whenever a feature expands access or handling of email.
- Record decisions that affect Gmail permissions, server-side processing, or user data retention.

---

## Phase 0 — Align scope and establish the baseline

**Goal:** Make sure everyone understands the first milestone and can build the starter project reliably.

### Activities

1. **Confirm MVP acceptance criteria**
   - Android application written in Kotlin.
   - Connect one Gmail account using a supported Google authorization flow.
   - Read and display a bounded set of messages.
   - No send, delete, archive, label modification, or other Gmail write operation.
   - No project-operated backend or third-party push-notification service.
2. **Inspect and record the baseline**
   - Confirm the Gradle/Android SDK/JDK versions needed to build.
   - Run the existing build and tests; note any baseline failures before feature work.
   - Replace starter app/package identity before release preparation, not as an unrelated blocker to prototyping.
3. **Set up repository hygiene**
   - Verify `.gitignore` excludes local environment files, secrets, build output, and machine-specific configuration.
   - Confirm no credentials, tokens, or real messages are tracked.
   - Decide on an open-source license before accepting public contributions or publishing distributable builds.
4. **Define initial product decisions**
   - Decide which message fields the prototype needs.
   - Set a bounded initial sync window and pagination behavior.
   - Decide which content, if any, is cached locally and how it is cleared.
5. **Create a small project backlog**
   - Break the phases below into issues or tasks with explicit acceptance criteria.

### Exit criteria

- The project builds from documented instructions, or existing build problems are recorded separately.
- The first milestone and out-of-scope operations are written down.
- No secrets or personal email are present in the repository.

---

## Phase 1 — UX and app shell with synthetic data

**Goal:** Test the core organization workflow without introducing OAuth or real email data.

### Activities

1. **Map primary screens and navigation**
   - Inbox/message list.
   - Message detail.
   - Account/connect state.
   - Settings/privacy/cache state.
2. **Build a visual prototype**
   - Use synthetic messages and account information.
   - Include loading, empty, offline, and error states.
   - Make unread and important/follow-up status distinguishable without color alone.
3. **Validate the organization concept**
   - Determine what “important” means in the initial product. Recommended: an app-owned follow-up marker, separate from Gmail's `IMPORTANT` label.
   - Keep follow-up actions out of the read-only Gmail boundary; a local app marker does not change Gmail.
4. **Accessibility pass**
   - Check labels, reading/focus order, font scaling, contrast, touch target size, and status announcements.
   - Test with TalkBack and a large display/font configuration.
5. **Add presentation tests where useful**
   - Verify message rendering states and navigation-critical behavior using synthetic data.

### Exit criteria

- A user can understand the inbox, detail, and follow-up concept without real Gmail access.
- The key screens remain usable at large text sizes and with screen-reader navigation.
- The product decision for app-owned follow-up state is documented.

---

## Phase 2 — Architecture and domain foundation

**Goal:** Establish only enough separation to make Gmail integration testable and keep provider-specific types out of the UI.

### Activities

1. **Define app-owned models**
   - Account identity and connection state.
   - Message metadata needed by the prototype, including account-scoped message/thread IDs.
   - Sync status and typed recoverable errors.
2. **Define repository boundaries**
   - Read messages for an account.
   - Refresh/paginate messages.
   - Read connection state and disconnect an account.
   - Keep interfaces independent of Android UI and Gmail SDK response classes.
3. **Add a fake repository**
   - Use it to power the prototype and deterministic tests.
   - Keep fixtures synthetic and minimal.
4. **Establish error and state handling**
   - Represent loading, stale data, refresh in progress, offline state, and recoverable failure explicitly.
5. **Choose dependencies deliberately**
   - Use the simplest approach compatible with current project conventions.
   - Avoid adding frameworks or extra Gradle modules without a concrete benefit.

### Exit criteria

- Screens can run against a fake repository.
- Domain and UI tests do not require a real Gmail account.
- Gmail-specific API models are not used directly as app presentation models.

---

## Phase 3 — Google authorization and read-only Gmail access

**Goal:** Connect one test account and fetch a limited set of Gmail messages without modifying Gmail.

### Activities

1. **Research current Google requirements**
   - Identify the supported native authorization approach for the Android app.
   - Determine the narrowest practical Gmail read scope for the exact fields/features planned.
   - Confirm whether the planned scopes trigger sensitive/restricted-scope verification or other distribution requirements.
   - Document consent-screen, test-user, and verification steps for development and release.
2. **Configure development authorization**
   - Use an application identity and OAuth configuration appropriate for Android.
   - Keep local-only values and credentials out of Git; do not embed a shared client secret in the mobile app.
   - Provide setup instructions with placeholders only.
3. **Implement account connection states**
   - Connect, user cancellation, authorization denied, expired/revoked access, and disconnect.
   - Explain requested access in user-facing language before the consent flow where appropriate.
4. **Implement the Gmail API adapter**
   - Fetch only required message metadata and content fields.
   - Handle pagination, rate limits, transient errors, and account identity.
   - Map Gmail responses into app-owned models.
5. **Enforce read-only behavior**
   - Keep all Gmail write API operations absent from this milestone.
   - Add a review/test check that the integration only invokes read operations.
6. **Add integration validation**
   - Test with a dedicated account containing synthetic messages.
   - Verify account cancellation, revoked access, empty inbox, slow network, and retry behavior.

### Exit criteria

- A dedicated test account can authorize and display a bounded set of messages.
- The app handles cancellation, authorization errors, and API failures without losing usable state.
- Gmail operations in the milestone are read-only and requested scopes are documented.

---

## Phase 4 — Local cache, sync, and privacy controls

**Goal:** Make the prototype resilient to intermittent connectivity while giving users clear control over locally stored email data.

### Activities

1. **Specify cache policy before implementation**
   - Identify precisely which fields/body content are cached.
   - Set retention/refresh expectations and define what “clear cache” removes.
   - Decide whether email-derived app data is excluded from Android backup.
2. **Select local persistence**
   - Choose a database/storage approach compatible with the project and minimum needs.
   - Add schema migrations and account-scoped keys if a database is used.
3. **Implement cache-first repository behavior**
   - Display cached content promptly and refresh it from Gmail as appropriate.
   - Record last successful sync and report freshness visibly.
   - Handle duplicate pages, updates, and partial refresh failures.
4. **Implement secure account lifecycle**
   - Store tokens using platform-appropriate secure mechanisms; never log tokens.
   - Handle token expiry/revocation and account disconnect.
   - Remove or invalidate the relevant account's cached data on disconnect according to the documented policy.
5. **Add privacy controls**
   - Clear cached email data without changing Gmail.
   - Explain local storage and sync behavior in settings/help copy.
6. **Test offline and lifecycle paths**
   - Airplane mode, stale cache, failed refresh, app restart, cache clear, and disconnect.
   - Verify backup/data-extraction configuration matches the chosen policy.

### Exit criteria

- Previously synced content follows the documented offline behavior.
- Users can see sync freshness and clear local email data.
- Disconnect/cache-clearing behavior is tested and does not issue Gmail write operations.

---

## Phase 5 — Important-message workflow and read-only prototype completion

**Goal:** Deliver the first useful end-to-end version for the intended personal workflow.

### Activities

1. **Implement app-owned follow-up markers**
   - Save/unsave a message for follow-up locally.
   - Keep this state distinct from Gmail labels and explain that it is app-only.
   - Ensure state is account-scoped and survives app restarts if local persistence is enabled.
2. **Implement the important/follow-up list**
   - Sort predictably, show enough message context to identify items, and support opening the original message detail.
   - Provide an obvious way to remove a marker and recover from accidental taps.
3. **Complete message detail behavior**
   - Render only the minimum content required by the first prototype.
   - Treat message HTML and links as untrusted; do not execute scripts or active content.
   - Make external navigation deliberate and safe.
4. **Complete operational states**
   - Loading, empty, stale, no connection, revoked access, rate-limited, and retry states.
5. **Run the acceptance checklist**
   - Connect one account.
   - Read messages and open a detail view.
   - Save a message for follow-up and find it later.
   - Clear local cache/disconnect and confirm Gmail remains unchanged.
6. **Gather personal-use feedback**
   - Use the prototype in the actual workflow and track cases where important information is still missed.

### Exit criteria

- The user can connect, read, mark for follow-up, revisit, and unmark without Gmail being modified.
- The core workflow works offline for cached data as documented.
- Known limitations and privacy behavior are documented.

---

## Phase 6 — Quality, accessibility, and private beta readiness

**Goal:** Make the prototype dependable enough to share with a small number of testers.

### Activities

1. **Test coverage and automation**
   - Unit-test domain rules, Gmail mapping, account separation, pagination, and sync-state transitions.
   - Add repository tests for cache-first behavior and refresh failures.
   - Add Android UI tests for connect outcomes where practical, reading messages, follow-up actions, and settings controls.
   - Add CI for Android build, unit tests, and lint/format checks.
2. **Accessibility and usability review**
   - Test TalkBack, large text, contrast, touch target size, orientation/small screens, and system insets.
   - Confirm all important states are communicated semantically and not only by color or position.
3. **Security/privacy review**
   - Verify no tokens/message content appear in logs or crash reports.
   - Re-check requested scopes, local storage, backups, disconnect, cache clear, and message rendering.
   - Publish a plain-language privacy notice before inviting testers to use real accounts.
4. **Open-source readiness**
   - Select/add an open-source license before inviting contributions.
   - Add contribution instructions and a security reporting path.
   - Document OAuth setup without publishing valid credentials.
5. **Private testing**
   - Start with dedicated accounts and synthetic mail; expand testing only after data-handling explanations are ready.
   - Collect feedback without collecting message content or credentials.

### Exit criteria

- No known critical security, data-loss, or accessibility issue remains.
- Build and test checks run consistently.
- Testers understand what data is accessed, cached, and deleted.

---

## Phase 7 — Evaluate next features (not part of the initial milestone)

**Goal:** Decide what to build next from observed usage rather than assumptions.

Evaluate each proposal independently for user value, Gmail scope impact, privacy, Android constraints, and maintenance cost.

### Candidate activities

- **Multiple Gmail accounts:** add only after single-account isolation, storage, and sync behavior are reliable.
- **Local notifications:** define what event should notify, how often the app may check, permission requirements, battery impact, and whether Android background scheduling can meet expectations. Notifications remain app-triggered; no third-party push provider is assumed.
- **Search, filters, reminders, or labels:** establish whether data can be processed on-device and whether the feature needs broader Gmail scope.
- **Gmail write actions:** require a separate product/security decision, explicit confirmation UX, updated permissions, and clear rollback/error behavior; remain out of scope until approved.
- **Additional providers:** introduce a provider abstraction only when a second provider is actually planned.
- **Backend:** first document why on-device operation is insufficient, what data leaves the device, security/hosting/operational duties, and alternatives. Discuss and agree on the technology stack before building any server-side functionality.
- **Desktop application:** reassess platform needs after the Android workflow is validated; do not assume Android UI or mobile authentication can be reused directly.

### Exit criteria

- The next milestone is chosen from evidence and documented with its scope, privacy impact, and acceptance criteria.

---

## Milestone summary

| Milestone | Phases | Deliverable |
|---|---:|---|
| Foundation | 0–1 | Buildable app shell and validated synthetic-data UX |
| Integration | 2–3 | One-account read-only Gmail vertical slice |
| Usable prototype | 4–5 | Cache-aware app with local follow-up workflow and privacy controls |
| Shareable prototype | 6 | Tested, accessible, documented private-beta build |
| Future roadmap | 7 | Evidence-based next feature decision |

## First tasks to start with

1. Run the existing Gradle build/test tasks and record baseline results.
2. Write acceptance criteria for the read-only prototype and confirm which message fields it needs.
3. Implement fixture-based inbox/detail/follow-up screens and validate their accessibility.
4. Research Google's current Android authorization and Gmail scope requirements before adding Gmail dependencies or credentials.
5. Define app-owned account/message models and a fake repository, then integrate Gmail behind that boundary.
