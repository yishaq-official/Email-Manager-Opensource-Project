# Email Manager

An open-source email organization app focused on helping people keep important messages from multiple Gmail accounts visible and easy to find. The project starts with a **read-only Android Gmail prototype** and aims to reduce important information getting lost in a busy inbox.

> **Status:** Early development. The current Android project is a starter scaffold; Gmail integration and product features are not implemented yet.

## Project decisions

- **Android app:** Kotlin is the chosen language for the mobile version. Continue with the existing native Android project rather than adding another mobile framework.
- **First milestone:** A read-only Android prototype that connects to Gmail and displays messages. Initial app features should not send, delete, archive, or modify email in Gmail.
- **Notifications:** Notifications should be triggered by the app itself. The project does not plan to depend on a third-party notification provider. The implementation method (for example, local scheduled checks or another Android-supported approach) will be decided when notification requirements are defined.
- **No separate server by default:** Aim for a fully functional app without operating a project backend or depending on third-party deployment. Add server-side functionality only if a demonstrated requirement cannot be met appropriately on-device. Discuss and agree on the backend and its technology stack before introducing one.
- **Secrets and local configuration:** Environment files and secrets must not be committed. Keep them ignored by Git; provide only placeholder examples when configuration documentation is needed.

See the project documentation for more detail:

- [`docs/PROJECT_PLAN.md`](docs/PROJECT_PLAN.md) — product analysis, feature roadmap, and design principles.
- [`docs/FOLDER_STRUCTURE.md`](docs/FOLDER_STRUCTURE.md) — proposed repository and package structure.
- [`docs/IMPLEMENTATION_PLAN.md`](docs/IMPLEMENTATION_PLAN.md) — phased implementation activities and milestone exit criteria.
- [`docs/ISSUES.md`](docs/ISSUES.md) — parent project issue and phase sub-issues with descriptions and acceptance criteria.
- [`docs/GMAIL_SETUP.md`](docs/GMAIL_SETUP.md) — Google Cloud, OAuth, and Gmail API setup notes.
- [`docs/CACHE_POLICY.md`](docs/CACHE_POLICY.md) — locally cached email fields, retention, backup, and clearing policy.

## Current project structure

```text
.
├── docs/
│   └── PROJECT_PLAN.md
└── EmailManager/
    ├── app/                 # Android application module (Kotlin/XML)
    ├── gradle/              # Gradle wrapper configuration and version catalog
    ├── build.gradle.kts
    └── settings.gradle.kts
```

The Android app currently contains the generated starter activity and resources. Gmail sign-in, Gmail API access, local email storage, notifications, and the email-management UI are future work.

## Getting started

### Requirements

- Android Studio with a compatible Android SDK and JDK for the project’s Gradle/Android Gradle Plugin versions.
- An Android device or emulator for running the app.

### Open and run

1. Open the `EmailManager/` directory in Android Studio.
2. Allow Gradle sync to complete and install any requested Android SDK components.
3. Run the `app` configuration on an emulator or connected Android device.

You can also use the Gradle wrapper from the `EmailManager/` directory:

```sh
./gradlew test
./gradlew assembleDebug
```

These commands validate/build the current scaffold; they do not indicate that Gmail functionality is available yet. If the wrapper script is not executable in your checkout, use `sh gradlew test` or `sh gradlew assembleDebug`.

## Planned first milestone: read-only Gmail prototype

The first milestone is deliberately narrow:

1. Implement an appropriate Google account authorization flow; never request or handle a user's Google password directly.
2. Request only the Gmail access needed to read messages, and explain that access to the user.
3. Display a bounded set of messages with clear loading, empty, offline, and error states.
4. Keep account identity and message data correctly separated, including when multiple accounts are added later.
5. Make the read-only boundary explicit: no Gmail write operations in this milestone.
6. Define what email data is cached locally, how long it is retained, and how the user can clear it or disconnect the account.
7. Test with synthetic or dedicated test-account email, never real personal email committed to the repository.

Google API scopes, OAuth configuration, and distribution/verification requirements should be checked against Google's current guidance before integration and public distribution. Do not commit OAuth secrets, signing keys, tokens, or real email data.

## Notifications and backend policy

The intent is for notifications to be initiated by the Android app, not delivered through a project-operated push service. Notifications are not part of the first read-only prototype unless they are needed to validate its core purpose. Before adding them, define whether the app checks for updates only while active or also uses Android background scheduling, and explain the battery, timing, permission, and privacy implications.

The default architecture should keep Gmail access, essential processing, and user data on the device where practical. A backend is not assumed. If a future feature appears to require server-side work, first document why on-device functionality is insufficient, what data the server would handle, the operational/security implications, and alternatives; then discuss the tech stack before implementing it.

## Privacy and security principles

- Use Google's supported authorization mechanisms and the narrowest practical permissions.
- Never store credentials or tokens in source control, logs, or ordinary preferences; use platform-appropriate secure storage.
- Treat email content and links as untrusted input. Do not execute active content from messages.
- Avoid collecting or transmitting message content beyond what the feature requires.
- Document local caching, retention, clearing, backup behavior, and account disconnection before public use.
- Keep test fixtures, screenshots, and bug reports free of personal email and secrets.

## Development and contribution

This project is at an early stage. Before accepting contributions for public use, establish a project license, contribution guidelines, code-of-conduct, and a responsible security-reporting process. Please open an issue to discuss substantial architectural changes, new Gmail permissions, server-side requirements, or features that modify Gmail data.

## License

No license has been selected yet. Until a license is added, do not assume that the repository grants permission to reuse, distribute, or modify its contents. A suitable open-source license remains a release-readiness decision.
