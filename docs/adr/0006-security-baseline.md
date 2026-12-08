# 0006: Security baseline for a public repository

- Status: accepted
- Date: 2026-12-08

## Context
The code is public, so attackers can read every line. The app handles
sign-in sessions and runs a microphone feature, and its users trust it with
religious practice.

## Decision
- **Secrets:** no secret in git. Keys come from `secrets.properties` or CI
  environment variables, and only public client keys ship.
- **Transport:** HTTPS only, system CAs only. Debug builds alone may reach
  the local web server.
- **Untrusted input:**
  - network data is decoded into typed models
  - bodies are size-capped
  - storage paths are validated
  - remote text is never rendered as HTML
- **Sign-in:** the system browser with PKCE. The session is in encrypted
  storage and excluded from backups.
- **CI:** CodeQL, a gitleaks secret scan, Dependabot, pinned versions and
  R8 in release.
- **Reporting:** vulnerabilities are reported privately (`SECURITY.md`).

## Consequences
- A leaked APK reveals nothing secret.
- A hostile network or server file can't crash the reader or write outside
  the app's folders.
- Contributors need `secrets.properties` only for sign-in and AI features,
  not for reading.

## Alternatives considered
- **Certificate pinning:** blocks MITM on compromised CAs, but a CDN
  certificate rotation would break every installed app. Revisit if the
  threat model changes.
