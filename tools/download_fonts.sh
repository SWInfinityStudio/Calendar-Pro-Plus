#!/bin/sh
# Downloads the 4 extra fonts and their SIL Open Font License texts (Google Fonts repo) into the app assets.
# If a font download fails, the app silently falls back to the System font for that choice.
mkdir -p app/src/main/assets/fonts app/src/main/assets/licenses
B=https://raw.githubusercontent.com/google/fonts/main/ofl
curl -fsSL "$B/poppins/Poppins-Regular.ttf" -o app/src/main/assets/fonts/Poppins-Regular.ttf || echo "Poppins font download failed"
curl -fsSL "$B/mukta/Mukta-Regular.ttf" -o app/src/main/assets/fonts/Mukta-Regular.ttf || echo "Mukta font download failed"
curl -fsSL "$B/baloo2/Baloo2%5Bwght%5D.ttf" -o app/src/main/assets/fonts/Baloo2.ttf || echo "Baloo 2 font download failed"
curl -fsSL "$B/notoserifdevanagari/NotoSerifDevanagari%5Bwdth%2Cwght%5D.ttf" -o app/src/main/assets/fonts/NotoSerifDevanagari.ttf || echo "Noto Serif font download failed"
curl -fsSL "$B/poppins/OFL.txt" -o app/src/main/assets/licenses/Poppins-OFL.txt || echo "Poppins licence download failed"
curl -fsSL "$B/mukta/OFL.txt" -o app/src/main/assets/licenses/Mukta-OFL.txt || echo "Mukta licence download failed"
curl -fsSL "$B/baloo2/OFL.txt" -o app/src/main/assets/licenses/Baloo2-OFL.txt || echo "Baloo 2 licence download failed"
curl -fsSL "$B/notoserifdevanagari/OFL.txt" -o app/src/main/assets/licenses/NotoSerifDevanagari-OFL.txt || echo "Noto Serif licence download failed"
ls -la app/src/main/assets/fonts app/src/main/assets/licenses
