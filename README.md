# CalendarPro+: Widgets & More (Android)
Store name: **CalendarPro+: Widgets & More**. Name under the launcher icon: Calendar Pro+.

Home-screen calendar widgets (4x2 and 2x2) for a Hindu / Marathi calendar: date, tithi, today's event and the next event.
Data: **28 Nov 2026 to 31 Dec 2027**. Events in **English (default) / Hindi / Hinglish**.
Version: see `version.properties` (currently 1.2.1).

## Debug APK banane ke steps (GitHub)
1. Naya repo banao, is folder ki **saari files** upload karo (hidden `.github` folder bhi; na dikhe to `.github/workflows/build.yml` aur `release.yml` GitHub par "Create new file" se banao).
2. **Actions → Build debug APK → Run workflow**.
3. Run ke **Artifacts → CalendarProPlus-debug-apk** se APK download karo, install karo.
Galaxy Store / GitHub / AdMob / keystore ke liye `RELEASE.md` dekho. Debug build mein hamesha Google ke test ads aate hain.

## Kya hai
- **Widget tap** = Calendar screen: **Calendar mode** (month grid, dots: orange = major, white = minor, din par tap = us din ke events) aur **List mode** (aane wale saare events, All / Major filter). Upar **gear icon** = us widget ki settings. Launcher se app kholo to bhi wahi screen (gear se widget chunna padta hai).
- **10 designs** (colours/glass): 1 Liquid glass (default), 2 Transparent glass (poora transparent), 3 Custom wallpaper, 4 Dark smoke glass, 5 Minimal flat pastel, 6 Aurora gradient, 7 Traditional kesariya, 8 AMOLED black, 9 Sunrise gradient, 10 Midnight blue and gold.
- **5 widget layouts** (4x2 aur 2x2 dono ke liye, designs se alag): 1 Classic, 2 Big date, 3 Centered, 4 Agenda (aage ke 2 events), 5 Tear-off calendar.
- **Auto-fit text**: font badalne par text widget ke andar fit hota hai (chhota ho jata hai), neeche se kat'ta nahi. "Next event" neeche se margin ke saath aata hai.
- **Border box on/off** and **corner roundness** slider (0 = square, 44 = very round).
- **5 fonts**: System (default), Poppins, Mukta, Baloo 2, Noto Serif.
- **Text**: har cheez (date, day/month, tithi, today, next) ka colour, size 60-150%, aur weight: Regular, Medium, SemiBold, Bold, ExtraBold, Black.
- **Custom wallpaper (design 3)**: transparency 0-100 (0 = full real photo) aur blur.
- **Tags**: major/minor on-off aur per-event change. 
- **Har setting ke saath Reset**, plus Reset ALL (Liquid glass, Classic layout, System font, English, border on, default colours).
- **Ads**: banner ad sirf calendar screen par (widget par kabhi nahi). **Premium**: ek rewarded ad = ek poora group 7 din ke liye: Layouts 2-5, Designs 4-10, Extra fonts, Custom wallpaper. Free: Liquid + Transparent glass, Classic layout, System font. 7 din baad free look par wapas, settings save rehti hain.
- Settings mein privacy policy, ad privacy choices aur open-source licenses (fonts ki OFL).
- Ek din mein kai events ho to "and" se jud ke dikhte hain.

## Data
- `app/src/main/assets/events.tsv` - `date|M/m|English|Hindi|Hinglish`. Edit karke commit karo.
- `app/src/main/assets/tithi.tsv` - `python3 tools/make_tithi.py` se banta hai (Aurangabad sunrise, amavasyant mahine).
- Sources: Nov-Dec 2026 = 2 images; 2027 major = English CalendarHindu PDF; minor = Kalnirnay Marathi PDF + CalendarHindu Hindi pages.

### Jo dates sources mein alag thi
| Event | Sources | Liya |
|---|---|---|
| Karka Sankranti | Kalnirnay 16 Jul | English PDF: 17 Jul |
| Vrishchika Sankranti | Kalnirnay 16 Nov | English PDF: 17 Nov |
| Amavasya (Mar) | Kalnirnay 7 aur 8 Mar | 7 Mar Darsha, 8 Mar Somvati |
| Lunar eclipse (Feb) | Kalnirnay 20, CalendarHindu 21 | 20 Feb |
| Nag Panchami, Shravan Somwar, Mangala Gauri | English PDF purnimant | PDF dates, "(Purnimant)", minor |
| Ekadashi vrat vs tithi | Kuch din tithi sunrise ke baad badalti hai (jaise 18 Jan) | tithi sunrise wali |
| Eid, Bakrid, Muharram | Chaand par nirbhar | "expected" |

Nahi liye: Goa/regional feasts, Parsi/Muslim/Jewish mahine ke shuru, Pitru Paksha ke roz ke shraddha, Panchak, Rahu kaal, world awareness days.

## Code
`Renderer.kt` (designs + 5 layouts + auto-fit), `CalendarActivity.kt` (calendar/list), `SettingsActivity.kt`, `TagEditorActivity.kt`, `Widgets.kt`, `Data.kt`, `Models.kt`, `Fonts.kt`, `Ui.kt`.
Code package `com.panchang.widget`; Play package name (applicationId) `com.calendarpro.plus`.
