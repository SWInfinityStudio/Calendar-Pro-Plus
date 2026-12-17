# CalendarPro+: Widgets & More (Android)

**Store name:** CalendarPro+: Widgets & More  
**Launcher icon name:** Calendar Pro+

Home-screen calendar widgets (`4x2` and `2x2`) for a Hindu / Marathi calendar: date, tithi, today's event and the next event.  
Data range: 28 Nov 2026 to 31 Dec 2027. Events in English (default) / Hindi / Hinglish.  
Version: see `version.properties` (currently `1.2.1`).

## Debug APK banane ke steps (GitHub)
1. Is folder ki saari files GitHub repo mein upload karein (hidden `.github` folder bhi; agar na dikhe to `.github/workflows/build.yml` aur `release.yml` GitHub par **Add file > Create new file** se banayein).
2. **Actions > Build debug APK > Run workflow** chalayein.
3. Run ke **Artifacts > CalendarProPlus-debug-apk** se APK download karke install karein.
4. Galaxy Store release, GitHub signing secrets aur AdMob setup ke liye `RELEASE.md` dekhein. Debug builds mein hamesha Google ke test ads aate hain.

## Kya hai
- **Widget tap = Calendar screen:** Calendar mode (month grid, dots: orange = major, white = minor, din par tap = us din ke events) aur List mode (aane wale saare events, All / Major filter). Upar gear icon = us widget ki settings. Launcher se app kholne par bhi wahi screen khulti hai (gear se widget chunna padta hai).
- **10 designs (colours/glass):** 1 Liquid glass (default), 2 Transparent glass (poora transparent), 3 Custom wallpaper, 4 Dark smoke glass, 5 Minimal flat pastel, 6 Aurora gradient, 7 Traditional kesariya, 8 AMOLED black, 9 Sunrise gradient, 10 Midnight blue and gold.
- **5 widget layouts** (`4x2` aur `2x2` dono ke liye, designs se alag): 1 Classic, 2 Big date, 3 Centered, 4 Agenda (aage ke 2 events), 5 Tear-off calendar.
- **Auto-fit text:** font badalne par text widget ke andar fit hota hai (chhota ho jata hai), neeche se kat'ta nahi. "Next event" neeche se margin ke saath aata hai.
- **Border aur roundness:** Border box on/off aur corner roundness slider (`0` = square, `44` = very round).
- **5 fonts:** System (default), Poppins, Mukta, Baloo 2, Noto Serif.
- **Text customization:** date, day/month, tithi, today aur next ke liye alag colour, size (`60–150%`), aur weight (Regular, Medium, SemiBold, Bold, ExtraBold, Black).
- **Custom wallpaper (design 3):** transparency `0–100` (`0` = full real photo) aur blur.
- **Tags:** major/minor on-off aur per-event change.
- **Reset:** har setting ke saath Reset, plus Reset ALL (Liquid glass, Classic layout, System font, English, border on, default colours).
- **Ads:** banner ad sirf calendar screen par (widget par kabhi nahi). Premium: ek rewarded ad = ek poora group 7 din ke liye (Layouts 2–5, Designs 4–10, Extra fonts, Custom wallpaper). Free: Liquid + Transparent glass, Classic layout, System font. 7 din baad free look par wapas, settings save rehti hain.
- **Settings links:** privacy policy (`PRIVACY.md`), ad privacy choices aur open-source licenses (fonts ki OFL).
- Ek din mein kai events ho to `"and"` se jud ke dikhte hain.

## Data
- `app/src/main/assets/events.tsv` — format: `date|M/m|English|Hindi|Hinglish`. Edit karke commit karein.
- `app/src/main/assets/tithi.tsv` — `python3 tools/make_tithi.py` se generate hota hai (Aurangabad sunrise, amavasyant mahine).
- **Factual scope:** Sirf standard Hindu / Marathi tithi dates aur major/minor festival names rakhe gaye hain. Isme third-party commentary, vrat kathas, Panchak, Rahu kaal, daily Pitru Paksha shraddhas, Goa/regional feasts, Parsi/Muslim/Jewish mahine ke shuru, ya world awareness days shamil nahi hain.
- **Date notes:**
  - Vrat/Ekadashi jahan tithi din mein badalti hai, wahan sunrise wali tithi use hui hai.
  - Chaand par nirbhar festivals (jaise Eid, Bakrid, Muharram) ko `"expected"` ke saath mark kiya gaya hai.
  - Kuch festivals jahan purnimant tradition ki date li gayi hai, unke saath `"(Purnimant)"` label diya gaya hai.
- Calendar dates aur festival listings standard public calendar references par based hain.

## Code & Configuration
- **Main files:** `Renderer.kt` (designs + 5 layouts + auto-fit), `CalendarActivity.kt` (calendar/list), `SettingsActivity.kt`, `TagEditorActivity.kt`, `Widgets.kt`, `Data.kt`, `Models.kt`, `Fonts.kt`, `Ui.kt`.
- **Internal code package (`namespace`):** `com.panchang.widget`
- **Store package name (`applicationId`):** `com.swinfinity.calendarproplus`
- **Ads & Privacy:** Release builds ki AdMob IDs aur `PRIVACY_URL` repo root ki `ads.properties` file se load hoti hain.

## Licenses
Bundled fonts (Poppins, Mukta, Baloo 2, Noto Serif) SIL Open Font License (OFL) ke under hain; complete licenses app ke **Settings > Open-source licenses** mein listed hain.
