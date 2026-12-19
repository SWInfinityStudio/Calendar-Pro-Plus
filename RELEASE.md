# Release guide: Galaxy Store first, then GitHub (and later Google Play)

Package name: `com.swinfinity.calendarproplus`  |  Version: `version.properties`  |  targetSdk 36

## 1. Signing key (already generated for you)
You received `calendarpro-release.jks` and `KEYSTORE-SECRETS-DO-NOT-COMMIT.txt` (64-character random password, RSA 4096).
1. Repo > Settings > Secrets and variables > Actions > New repository secret. Create 4 secrets using the values in the txt file:
   `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
2. Keep the .jks and the txt in 2 safe places (password manager / encrypted cloud / pendrive). **Never commit them** (they are already in .gitignore).
3. The key was created inside an AI chat session. For maximum safety you can make your own instead, before the FIRST public release (afterwards the key can not be changed):
   `keytool -genkeypair -keystore calendarpro-release.jks -storetype PKCS12 -alias calendarpro -keyalg RSA -keysize 4096 -validity 10000`
   (use a long random password, e.g. `openssl rand -hex 32`) and replace the 4 secrets.

## 2. Unity Ads setup (needed to earn money)
1. Create a Unity Dashboard account (cloud.unity.com) and add your Android app.
2. Note your numeric `UNITY_GAME_ID` and standalone placements (`Banner_Android` and `Rewarded` — skip `BP_*` bidding placements).
3. Put the 3 values in `ads.properties`: `UNITY_GAME_ID`, `UNITY_BANNER_PLACEMENT_ID`, `UNITY_REWARDED_PLACEMENT_ID`. Commit.
4. In Unity Dashboard Ad Controls / Content Filtering, block gambling, real-money / online money gaming, alcohol/tobacco, and mature (18+) ads to match PhonePe Appstore 3+ policy.
5. Debug builds always run with `testMode = true` (Unity test ads). Never click your own live ads (account ban risk).

## 3. Build the release APK
Actions > **Release build (signed APK + AAB)** > Run workflow. Artifact `CalendarProPlus-release` contains `app-release.apk` (Galaxy Store, GitHub) and `app-release.aab` (Google Play).
Make sure your real Unity Ads IDs are set in `ads.properties` before building.

## 4. Galaxy Store (Samsung Seller Portal)
1. Create a Samsung account, then register at seller.samsungapps.com.
2. Request **Commercial Seller** status (needed even for free apps with ads/IAP; bank/PayPal and identity details are asked; approval takes time).
3. Add New App > Android. Upload `app-release.apk` (APK, not AAB). Samsung needs target API 33+ and 64-bit: both are met.
4. Fill in: name, description (`store/listing.md`), icon (`store/icon-512.png`), screenshots (use a neutral wallpaper), content rating, countries, privacy policy URL, and the ads declaration if the form asks.
5. Submit for review. Read Samsung's App Distribution Guide section on ads and the IP infringement checklist before submitting.
6. Every update: raise `version.properties` (VERSION_CODE +1), build, upload the new APK.

## 5. GitHub Release
Releases > Draft a new release > new tag `v1.2.0` > attach `app-release.apk` > Publish.
Releases of a public repo are public, and so is the code. For a private repo, make a separate public repo only for Releases.
An APK from GitHub and an APK from a store can have different signatures; users should stay with one source.

## 6. Before you publish (checklist)
- [ ] Real Unity Ads ids in `ads.properties`.
- [ ] `PRIVACY.md` hosted on a public URL (GitHub Pages), URL set as `PRIVACY_URL` in `ads.properties`, e-mail filled in.
- [ ] Calendar data: the festival list was compiled from published calendars. Dates are facts, but a publisher's selection and wording can be protected. Get written permission from the publishers, or verify and rewrite the list from independent sources. Never use their names or logos in the app or store listing. This is not legal advice.
- [ ] Search Galaxy Store and Google Play for other apps called "Calendar Pro+".
- [ ] Screenshots use a neutral wallpaper (no characters or logos you do not own).
- [ ] Tested the release APK on a real phone: widget, calendar screen, one rewarded ad, one banner.

## 7. Google Play (later)
Developer account (one-time fee), upload the `.aab`, Data safety form must declare ads and advertising ID, privacy policy URL, content rating. Google requires targetSdk 36 for new apps and updates from 31 Aug 2026 (already set). New personal accounts may need closed testing first: check the current rule in Play Console.
