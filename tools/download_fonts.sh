#!/bin/sh
# Downloads the 4 extra fonts (Google Fonts, SIL Open Font License) into the app assets.
# If a download fails, the app silently falls back to the System font for that choice.
mkdir -p app/src/main/assets/fonts
B=https://raw.githubusercontent.com/google/fonts/main/ofl
curl -fsSL "$B/poppins/Poppins-Regular.ttf" -o app/src/main/assets/fonts/Poppins-Regular.ttf || echo "Poppins download failed"
curl -fsSL "$B/mukta/Mukta-Regular.ttf" -o app/src/main/assets/fonts/Mukta-Regular.ttf || echo "Mukta download failed"
curl -fsSL "$B/baloo2/Baloo2%5Bwght%5D.ttf" -o app/src/main/assets/fonts/Baloo2.ttf || echo "Baloo 2 download failed"
curl -fsSL "$B/notoserifdevanagari/NotoSerifDevanagari%5Bwdth%2Cwght%5D.ttf" -o app/src/main/assets/fonts/NotoSerifDevanagari.ttf || echo "Noto Serif download failed"
ls -la app/src/main/assets/fonts
