# Gmail API development setup

This guide configures the Android prototype for a **single-account, read-only Gmail integration**. Google Cloud configuration is user-owned and is not committed to this repository. See [`CACHE_POLICY.md`](CACHE_POLICY.md) for the current on-device cache policy.

## Important access and verification note

The app requests the Gmail scope:
- The app requests the restricted Gmail scope `https://www.googleapis.com/auth/gmail.readonly`, plus `openid` and `https://www.googleapis.com/auth/userinfo.email` to identify the account associated with the Gmail access token. The account identity request is made directly to Google's userinfo endpoint; no separate server is involved.

Google currently classifies `gmail.readonly` as a **restricted Gmail scope**. Apps distributed publicly that access restricted-scope data may need Google OAuth verification and, depending on how data is processed or transferred, a security assessment. Verify the current requirements for the planned distribution model before inviting users or publishing a release. Open-source status does not exempt an app from those requirements.

- The integration uses Android's Google Identity Services `AuthorizationClient` for authorization. It does not collect a Google password, use a server client secret, or request offline access. Access tokens are held in memory in this prototype, and mail data is not persisted by Phase 3.

## Google Cloud setup

1. Create or select a Google Cloud project you control.
2. Enable the Gmail API for that project.
3. Configure the OAuth consent/branding details as required by Google. Add a privacy policy URL before public distribution.
4. Create an **Android OAuth client** for the app's package name and the SHA-1 signing certificate used by your local debug build.
5. Add the Gmail read scope and the account identity scopes (`openid` and `userinfo.email`) to the consent configuration. Add your Google account as a test user while the consent screen is in testing mode.
6. Do not request offline access, create/use a client secret in the Android app, or create a backend just for this authorization flow.
7. Confirm the app's package name and signing certificate match the Android OAuth client exactly.

## Local configuration

Create the Android OAuth client using the app's package name and signing certificate as described above. No OAuth client ID or client secret needs to be added to app source or `local.properties` for the current direct `AuthorizationClient` flow.

Do not commit `local.properties`, client secrets, tokens, or signing keys. Do not put a shared confidential client secret in the app. Authorization stays disabled until the project has working Google OAuth configuration; add the required local setup check before enabling real-account use.

## Test safely

- Use a dedicated test Google account, not an account containing sensitive personal or work mail.
- Start with a small inbox or test messages and check the consent screen carefully.
- Confirm account cancellation and denial leave the app usable.
- Confirm the app only makes Gmail `GET` calls and does not modify email or labels.
- Do not capture or share access tokens, message bodies, or screenshots containing real email.
- Fetched message data is cached in the app-private SQLite database according to [`CACHE_POLICY.md`](CACHE_POLICY.md). OAuth access tokens remain memory-only and are not persisted.

## Current scope limitations

- One active Gmail account at a time.
- Up to 25 recent messages are listed; the Gmail API returns IDs first, and the app fetches each message's details separately.
- The first plain-text body part is shown. HTML rendering, attachment handling, pagination beyond the initial bounded list, background sync, and notifications are not implemented.
- App-owned follow-up markers are cached locally and are not written to Gmail.
- The app does not ask for refresh tokens or offline access. A later session may require authorization again.

## Official references

- [Authorize access to Google user data on Android](https://developer.android.com/identity/authorization)
- [Choose Gmail API scopes](https://developers.google.com/workspace/gmail/api/auth/scopes)
- [Gmail `users.messages.list`](https://developers.google.com/workspace/gmail/api/reference/rest/v1/users.messages/list)
- [Gmail `users.messages.get`](https://developers.google.com/workspace/gmail/api/reference/rest/v1/users.messages/get)
