# Versioning

The app uses [semantic versioning](https://semver.org): `MAJOR.MINOR.PATCH`.

- **PATCH** (0.1.0 → 0.1.1): fixes and small tweaks.
- **MINOR** (0.1.0 → 0.2.0): new features or recipe/photo/translation batches.
- Until Google Play launch the app stays on 0.x. Versions 0.1.0 to 0.11.1 were set afterwards from the
  merged pull requests (see CHANGELOG.md).
- **MAJOR** (0.x → 1.0.0): the first Play Store launch, then big changes that break things for users.

## One source of truth

`version.properties` holds `VERSION_NAME`. Gradle reads it for `versionName` and for `versionCode`:

```
versionCode = 1,000,000 + MAJOR*10,000 + MINOR*100 + PATCH      (0.1.0 → 1,000,100, 1.2.3 → 1,010,203)
```

Each part is 0-99. Google Play needs `versionCode` to only go up; the formula guarantees that whenever the
version goes up, and it starts above the old CI-run-number codes, so test phones update cleanly. The number
shows in the app at the bottom of **Settings and credits**.

Plain builds between releases keep the last released version; the `latest` test release title shows the
version and the commit.

## Releasing a version

1. Make sure the changes since the last release are listed under `## [Unreleased]` in `CHANGELOG.md`.
2. `python tools/release/version.py bump minor` (or `patch` / `major`). This sets `version.properties` and
   turns Unreleased into the new dated section.
3. Commit, open a PR, merge it once checks pass.
4. Tag the merge commit: `git tag v0.2.0 <sha>` then `git push origin v0.2.0`.
   The **Version release** workflow then creates the GitHub release for that tag, with the changelog text
   and the test APK attached (`grabprep-0.2.0.apk`).
5. For Google Play, run **Release bundle** on that tag and follow `docs/release-checklist.md`.

`python tools/release/version.py check` (also run by the local check and CI) fails if the version has no
changelog section.
