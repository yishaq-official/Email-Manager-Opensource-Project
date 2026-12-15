# Email Manager — Project Analysis and Roadmap

## 1. Purpose and product direction

Email Manager is intended to help a person keep important messages from multiple Gmail accounts visible, organized, and actionable, reducing the chance that useful information gets buried in a busy inbox. The initial personal-use focus is an advantage: it lets the project solve a real workflow before taking on the cost of supporting many users, providers, and platforms.

The open-source goal can follow naturally, but email is sensitive data. Trust, transparent data handling, a secure sign-in flow, and reliable sync matter as much as an attractive interface. The product should make it easy to find and track important mail without silently changing or deleting the user's Gmail data.

### Product principles

- **User control:** Start read-only; make every Gmail-changing action explicit and reversible where possible.
- **Privacy by default:** Request the narrowest practical Google permissions; avoid collecting or transmitting message content outside the device unless a clearly explained feature requires it.
- **Clarity over automation:** Explain why a message is highlighted or grouped. Make user-created rules predictable; do not promise perfect automatic importance detection.
- **Accessible organization:** Important information should be quick to scan and usable with assistive technology, keyboard, and varied display settings.
- **Incremental scope:** Prove the core workflow with one account and a small feature set before expanding.
- **Provider boundaries:** Keep Gmail-specific API details behind an integration layer so future providers are possible without making them an MVP requirement.

## 2. Repository baseline

At the time of writing, the project contains an Android Gradle application under `EmailManager/`:

- Kotlin `MainActivity` and an XML layout, using AppCompat and AndroidX.
- An Android application module and basic JUnit/instrumented-test dependencies.
- No implemented email domain model, Gmail authentication/API integration, local persistence, sync, product UI, desktop application, or project documentation was found in the inspected scaffold.

This means the immediate deliverable is a native Android prototype. Keep the first implementation aligned with this existing app rather than introducing a second platform or a large backend prematurely. Before release, replace the example package/application identity and review SDK targets, backup behavior, permissions, and signing configuration.

## 3. Suggested MVP

The MVP should prove the central promise: users can connect an account, identify important messages, and return to them reliably.

### Include

1. **Google account connection** using the supported Google authorization flow and Gmail API. Explain requested access before consent, handle cancellation/revocation, and provide disconnect.
2. **One-account read-only inbox** with a bounded recent-message window, pagination, refresh, loading/empty/error states, and clear account identity. Multi-account support can be the next increment if it substantially complicates the first integration.
3. **Important-message triage:** a focused list of items the user chooses to save/mark important, with a clear way to undo. Prefer an app-owned local marker in the first release; do not conflate it with Gmail's `IMPORTANT` label or modify Gmail without an explicit design decision.
4. **Message summaries and detail:** sender, subject, date, snippet, unread status, and a safe message-reading view. Avoid rendering untrusted HTML directly in a privileged WebView; sanitize/disable active content and handle remote images deliberately.
5. **Search and basic filters** over the data already loaded, with honest indication when results are limited by the sync window.
6. **Offline-friendly display** of cached list/detail data, with visible freshness and retry behavior. Clearly define what is cached and how users clear it.
7. **Accessible, responsive Android UI:** scalable text, sufficient contrast, screen-reader labels/order, touch targets, non-color-only status cues, and keyboard/navigation support where applicable.
8. **Settings:** connected account, sync status/window, privacy/data explanation, clear local cache, disconnect account, and app version/open-source notices.

### Defer until the MVP is proven

- Sending mail, deleting, archiving, moving, or modifying Gmail labels.
- Automatic AI classification, summarization, or cloud-based content processing.
- Push notifications, background continuous sync, attachments management, rules engine, shared/team inboxes, and broad provider support.
- Desktop application and cross-device synchronization.

These features add permission, privacy, operational, and support costs. Add them only when a concrete user need and safe design are established.

## 4. User journeys to validate

Use these flows to guide prototype and acceptance criteria:

1. A user connects a Google account, understands the access request, and can cancel or disconnect without ambiguity.
2. The user sees recent messages and can distinguish unread, already saved, and newly synced items without relying only on color.
3. The user marks a message for follow-up, finds it later in the important list, and can unmark it.
4. The user opens a message safely and can return to the list without losing position.
5. The user loses connectivity, sees cached content and its age, and can retry sync.
6. The user clears cached mail and understands whether this affects Gmail (it should not in the read-only MVP).

Validate these flows with the intended personal workflow first; ask a few people with different inbox habits to try them before broadening the feature set.

## 5. Architecture direction

Keep the code modular enough to test and evolve, without overengineering a single-user prototype. A practical Android structure is:

- **Presentation:** Activities/fragments or another UI approach chosen consistently, screen state, navigation, accessibility semantics.
- **Domain:** message/account types and use cases such as `ObserveImportantMessages`, `RefreshInbox`, and `MarkForFollowUp`; no Android/Gmail SDK types in core rules.
- **Data:** repository interfaces, local database/cache, Gmail API adapter, token/auth integration, sync coordination, and mapping between provider and app models.

A useful flow is `UI -> use case/repository -> local store + Gmail adapter`. Treat local storage as the UI's source of truth; sync updates it, and the UI observes it. Add explicit sync state and error categories instead of mixing network calls into UI code.

### Data model (initial sketch)

- `Account`: stable local ID, provider, display address, connection state; never store a plaintext access/refresh token as ordinary profile data.
- `Message`: account ID, provider message/thread IDs, sender fields, subject, snippet, received timestamp, unread state, and the minimum body representation needed for the reader.
- `FollowUp`: account/message reference, user-owned saved/important state, optional note or reminder only if validated by the MVP.
- `SyncState`: last successful sync, current status, and recoverable error information.

Use account-scoped identifiers: Gmail message IDs are not globally unique across accounts. Avoid storing full bodies or attachments unless a feature requires them; establish retention and clear-cache behavior up front.

## 6. Gmail integration and security

- Use Google's documented OAuth 2.0/native authorization flow and Gmail API; never ask users for their Google password and never embed a client secret in the Android app.
- Request the narrowest scope that supports the specific released functionality. Gmail scopes can be restricted/sensitive and may require Google verification, a privacy policy, and additional security assessment depending on the scopes and distribution. Confirm current requirements before publishing; do not assume open-source status waives them.
- Keep authorization tokens in platform-appropriate secure storage, exclude secrets and message content from logs/crash reports, and handle token expiry, revocation, account removal, and API rate limits.
- Use TLS for network traffic. If a backend is not essential, avoid one initially; a backend handling mail content creates substantial security, compliance, hosting, and incident-response obligations.
- Treat sender names, subjects, snippets, bodies, and links as untrusted input. Escape UI text, avoid executing message HTML/scripts, and require confirmation for external navigation.
- Add a privacy policy and a plain-language data inventory before any public release. Document what stays on-device, what is sent to Google, what is stored, retention, deletion, and diagnostics.
- Decide explicitly whether Android backup includes app data. Email-derived cache and tokens should not be copied to an uncontrolled backup by default; configure and test backup/data-extraction rules accordingly.

## 7. Accessibility and visual quality

Accessibility is a product requirement, not a polish phase. Follow Android accessibility guidance and test with TalkBack, large font/display scaling, dark theme if supported, and contrast checks. Use semantic labels and logical focus order; make row actions independently reachable; expose unread/important status in text or semantics; support system insets and different screen sizes. Prefer a calm visual hierarchy and restrained emphasis so the important list is useful rather than another noisy inbox.

## 8. Testing and quality practices

- **Unit tests:** importance/follow-up rules, Gmail-to-domain mapping, account isolation, sync-state transitions, and error handling.
- **Repository tests:** cache-first reads, refresh/pagination, stale data, duplicate updates, and offline behavior.
- **UI/instrumented tests:** sign-in outcomes where feasible, list/detail navigation, mark/unmark, accessibility labels, and destructive-looking actions being absent or confirmed.
- **Manual checks:** TalkBack, font scaling, airplane mode, revoked permissions, expired credentials, empty inbox, long subjects/senders, and slow/failing API calls.
- Keep test accounts and fixtures free of real personal email. Do not put tokens or message content in test logs or committed fixtures.
- Add CI for formatting/lint, unit tests, and Android build. Keep dependency versions reviewed and updates reproducible.

## 9. Phased implementation plan

### Phase 0 — Product and repository foundation

- Write down the top personal workflow and define a small success measure (for example, finding a saved message quickly and not losing a follow-up).
- Confirm the first platform is Android and define the MVP's Gmail access and cache boundaries.
- Rename example app identity/package when ready; add README, license, contribution guidance, issue templates, and privacy/data-handling notes before inviting contributions.
- Establish lint/test/build CI and a basic architecture/package layout.

**Exit:** the project builds reproducibly; scope and privacy assumptions are written down; no credentials or real email are in source control.

### Phase 1 — UX prototype with local fixtures

- Implement the account shell, inbox/list, important list, message detail, search affordance, and settings using fake data.
- Validate the primary flows, accessible interaction, responsive layouts, and empty/loading/error states before connecting real mail.

**Exit:** users can complete the key flows with fixture data; screen-reader and large-text issues are addressed.

### Phase 2 — Read-only Gmail vertical slice

- Implement Google sign-in/authorization, one-account Gmail read, bounded pagination, local persistence, refresh, and recoverable error states.
- Verify minimum scopes and current Google verification/distribution requirements.
- Add cache clear/disconnect and test authorization revocation and offline mode.

**Exit:** a test account can sync and browse recent mail without any Gmail write action; data handling is documented and exercised.

### Phase 3 — Follow-up workflow and private beta

- Implement app-owned save/important state, sorting/filtering for follow-ups, and reliable cache/sync behavior.
- Add user-facing privacy information, accessibility review, crash-free/error monitoring that excludes sensitive content, and beta feedback channels.

**Exit:** the intended user can consistently find saved messages; no critical security/accessibility issues remain.

### Phase 4 — Multi-account and carefully selected enhancements

- Add additional Gmail accounts with strict account-level data separation and per-account sync/error status.
- Consider reminders, labels, push, or write actions only after user feedback and a permissions/privacy review for each feature.

### Phase 5 — Desktop strategy

Do not commit to a desktop framework until the Android MVP is validated. Reassess the UI, shared-code requirement, authentication model, and target operating systems. Options include a separate desktop client sharing a provider-independent domain/API layer, or a deliberate move to a cross-platform stack if maintaining multiple clients is justified. Avoid assuming Android UI code or Google mobile OAuth can simply be reused on desktop. Desktop sign-in, secure token storage, packaging, updates, accessibility, and platform-specific testing need their own design.

## 10. Open decisions and risks

| Decision / risk | Recommended starting point | Revisit when |
|---|---|---|
| Android vs. cross-platform | Build on the existing Android scaffold first | Desktop becomes an active requirement or shared UI/code materially reduces maintenance |
| One vs. multiple accounts | One account for the first Gmail vertical slice; design IDs account-scoped | The single-account core is reliable |
| Importance semantics | App-owned follow-up marker; label it clearly | Users specifically want Gmail `IMPORTANT` synchronization |
| Email body caching | Cache only what the initial reader needs; define clear-cache behavior | Offline reading is a validated need |
| Backend | No backend initially if direct API integration meets requirements | Cross-device sync, server-side notifications, or another justified capability requires it |
| Provider support | Gmail only | A second provider is requested and its auth/API constraints are understood |
| AI features | Out of scope initially | There is a specific benefit, opt-in consent, and a privacy-preserving design |
| Google API review | Confirm scopes and verification requirements early | Before distributing builds beyond personal/test use |

## 11. Open-source readiness checklist

Before asking the public to rely on the app:

- Choose and add an OSI-approved license; document third-party dependency licenses.
- Replace `com.example` identity with a project-owned application ID and define a release/signing process.
- Publish setup instructions, supported Android/API versions, known limitations, roadmap, and contribution/code-of-conduct guidance.
- Provide a privacy policy and explain Google OAuth consent/testing configuration without exposing credentials.
- Add CI, reproducible builds where practical, dependency update/security review, and a responsible vulnerability reporting path.
- Keep secrets out of Git; use test accounts and synthetic email data in examples and screenshots.
- State clearly that this is an independent open-source project and avoid implying Google endorsement.

## 12. Immediate next steps

1. Agree that the first milestone is a read-only Android Gmail prototype, with app-owned follow-up markers.
2. Add a README describing purpose, current scaffold status, and setup.
3. Sketch the inbox/important/detail/settings flows and test them with fixture data.
4. Research the current Google authorization and Gmail scope verification requirements for the exact planned distribution model.
5. Define the first domain models/repository interfaces and add unit tests before wiring network calls into UI code.
6. Build one secure, end-to-end vertical slice before adding multi-account, notifications, or desktop work.

This roadmap is a starting hypothesis, not a fixed contract. Revisit scope after using the prototype and receiving feedback, especially where convenience would increase access to or retention of sensitive email data.
