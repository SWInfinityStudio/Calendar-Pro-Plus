# Release guide (Play Store + signed APK)

Package name: `com.calendarpro.plus`  |  targetSdk 36 (Google Play requirement from 31 Aug 2026)

## 1. Signing key (ek baar, aur sambhal ke rakhna)
Apne computer par (JDK chahiye) ye command chalao:

    keytool -genkeypair -v -keystore calendarpro-release.jks -alias calendarpro -keyalg RSA -keysize 2048 -validity 10000

Password aur naam poochhega. **calendarpro-release.jks file aur passwords kisi safe jagah (cloud + pendrive) mein 2 copy rakho.** Kho gayi to Play Store par app update nahi kar paoge (Play App Signing mein upload-key reset ho sakti hai, par jhanjhat hai).

## 2. GitHub Secrets
Keystore ko base64 text banao:
- Linux/Mac: `base64 -w0 calendarpro-release.jks`
- Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("calendarpro-release.jks"))`

Repo → Settings → Secrets and variables → Actions → New repository secret. Ye 4 secrets banao:
- `KEYSTORE_BASE64` = upar ka lamba text
- `KEYSTORE_PASSWORD` = keystore password
- `KEY_ALIAS` = `calendarpro`
- `KEY_PASSWORD` = key password

## 3. Release build chalao
Actions → **Release build (signed APK + AAB)** → Run workflow (ya `git tag v1.1.0` push karo).
Artifacts → **CalendarProPlus-release** mein `app-release.apk` (direct install / share) aur `app-release.aab` (Play Store upload) milte hain.

## 4. Har update par
`version.properties` mein **VERSION_CODE badhao (+1, hamesha)** aur VERSION_NAME badlo (jaise 1.1.1). Phir release build.

## 5. Play Console
1. play.google.com/console par developer account (one-time fee, abhi $25). 
2. Create app → name **Calendar Pro+**, category Tools (ya Lifestyle), free.
3. Production / Testing track mein `.aab` upload karo. Pehle Internal testing se phone par test karna achha hai.
4. Store listing: icon `store/icon-512.png`, feature graphic 1024x500 (aap banao), phone screenshots (kam se kam 2: widgets aur calendar screen), text `store/listing.md` se.
5. App content: Privacy policy URL (`PRIVACY.md` ka text kisi page par host karo, jaise GitHub Pages), Data safety = **no data collected**, content rating questionnaire, ads = none.
6. Naye personal developer accounts par Google production se pehle closed testing maangta hai (pehle 12 testers, 14 din). Console mein current rule check kar lena.
7. Target API: Google ne 31 Aug 2026 se naye apps aur updates ke liye API 36 maanga hai; ye already set hai. Naya Android aane par `compileSdk` / `targetSdk` badhana padega.
