# Local Email Cache Policy

This policy applies to the Android Gmail prototype beginning with Phase 4.

## Data stored on device

After a user explicitly connects Gmail, the app stores the most recent bounded window fetched by the prototype (up to 25 messages) in the app's private SQLite database:

- Account-scoped message identifier.
- Sender display/address, subject, snippet, and received timestamp.
- Plain-text body content returned by the current reader.
- Unread status.
- The app-owned follow-up marker.
- Cache timestamp, used for expiry and sync freshness.

The app does not store attachments, raw MIME, HTML bodies, OAuth access tokens, refresh tokens, or Google credentials in this database. Access tokens are held in memory only in this phase.

## Retention and use

- Cached messages are removed when older than **30 days**.
- The cache contains only the bounded message window fetched by the current prototype; it is not a complete mailbox archive.
- Cached messages are shown when available, including after a transient refresh failure. The UI must show the last successful sync/freshness and must not present stale cached results as newly refreshed.
- The cache is local to the app installation and excluded from Android cloud backup and device transfer.

## User controls

- **Clear cached Gmail messages** deletes the local message cache and app-owned follow-up markers for the connected account. It does not change Gmail.
- **Disconnect account** clears that account's local messages and in-memory authorization state, then clears the locally cached Google access token when possible. It does not delete or alter Gmail messages.
- A user can reconnect and fetch the bounded message window again.

## Security and privacy notes

- Email content is sensitive and treated as untrusted input; the prototype displays plain text only.
- No email content or credentials should be logged or included in test fixtures, analytics, or crash reports.
- The cache database uses Android app-private storage, but it is not separately encrypted in this phase. Do not claim encryption at rest beyond the platform's standard app sandbox/device protections.
- A future change to fields, retention, backup, or server-side handling requires an updated policy and user-facing disclosure.
