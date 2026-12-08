# Security policy

Noor is open source and used by people reading the Quran, many of them on
shared or low-end phones. We take reports seriously and thank reporters in
the release notes (unless you prefer not to be named).

## Reporting a vulnerability

Please **do not open a public issue**. Use GitHub's private
[security advisory form](../../security/advisories/new) for this repository.
Include the app version, Android version, steps to reproduce and the impact.
You'll get an answer within 7 days.

## What this app does to stay safe

- **No secrets in the repository.** Keys live in a git-ignored
  `secrets.properties` (or CI secrets). Only public client keys ship in the
  app; the Supabase database is protected by row-level security.
- **HTTPS only**, system certificate authorities only
  (`app/src/main/res/xml/network_security_config.xml`). Debug builds may
  reach the local web server; release builds cannot.
- **Strict input handling.** Network files are decoded into typed models,
  size-capped, and storage paths are checked against traversal
  (`core/storage/.../SafePath.kt`).
- **Sign-in** (when added) uses the system browser with PKCE, never a
  WebView; the session is stored encrypted and excluded from backups.
- **Privacy.** Recitation audio is analysed on the device only and never
  uploaded. Logs never contain personal data.
- **Supply chain.** Versions are pinned in `gradle/libs.versions.toml`;
  Dependabot proposes upgrades; CI runs CodeQL and a secret scan.
