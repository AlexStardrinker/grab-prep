# Google Play release checklist

## One-time setup
- [ ] Google Play developer account (needs the DUNS number for an organisation account)
- [ ] Upload key: run `tools\release\make-upload-key.ps1`; keep two copies of the key file and the password
- [ ] GitHub secrets: `UPLOAD_KEYSTORE_BASE64`, `UPLOAD_KEYSTORE_PASSWORD`, `UPLOAD_KEY_PASSWORD`, `UPLOAD_KEY_ALIAS` (= `upload`)
- [ ] Turn on Play App Signing when creating the app (Google keeps the real signing key)
- [ ] In-app product `full_unlock` (one-time, id `full_unlock`, see `Unlock.kt`) created and active
- [ ] Store listing text from `fastlane/metadata/android/` pasted per language; screenshots, icon, feature graphic
- [ ] Privacy policy URL: https://alexstardrinker.github.io/grab-prep/privacy/
- [ ] Data safety form: no data collected or shared by the app; the Play Billing library adds internet access
      (see the manifest comment). Data is not encrypted in transit by us because we send none. Users can delete
      their data by uninstalling.
- [ ] Content rating questionnaire, target audience (not for children), ads: none

## Before every release
- [ ] `main` is green (Build workflow)
- [ ] Version bumped and tagged (docs/versioning.md); run **Release bundle** on that tag
- [ ] Run workflow **Release bundle**; it fails if the build has the test unlock on or is over 180 MB
- [ ] Install the bundle on a real phone through Play **internal testing** (not the GitHub test APK)
- [ ] With a licence-tester Google account: buy the unlock, kill the app, reopen offline (stays unlocked),
      refund it in Play Console (locks again), buy again, and reinstall to check "Restore"
- [ ] Walk through TalkBack once on Cook tonight, a recipe and Cook mode
- [ ] Check the first start on a low-end phone for stutter in the photo lists
- [ ] Upload the `mapping.txt` from the run (crash reports stay readable)

## Rollback
- Halt the staged rollout in Play Console, then ship a fixed build with a higher version code.
  Version codes come from `version.properties` and only go up (docs/versioning.md): bump the patch version.

## Size
Play's limit for the base module is 200 MB (`tools/release/check_release.py` guards at 180 MB). If the photo
pack outgrows that, move `photos.pack` and `photos.idx` into a Play Asset Delivery install-time pack.
