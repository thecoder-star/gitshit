GitShit
=======

An unofficial Android client for GitLab. Not affiliated with or endorsed by GitLab.

MVP 0.1.0
- Connect to GitLab.com or a self-hosted GitLab instance over HTTPS.
- Authenticate with a personal access token that has read_api scope.
- Browse up to 50 projects you are a member of.
- Dark UI with orange accents.
- Stores the token using AndroidX EncryptedSharedPreferences.

Build APK: pushes to main and manual workflow runs build a debug APK with GitHub Actions. Open Actions, select Build Android APK, then download the GitShit-debug-apk artifact.

Requirements: Android 8.0 (API 26) or newer; GitLab PAT with read_api scope; HTTPS server URL.
