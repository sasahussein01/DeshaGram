#!/usr/bin/env bash
# Downloads Apple SF Pro / SF Mono from Apple's official design-resources CDN at build time and
# copies them over the stock Roboto assets (same file names, so no code changes are needed).
# Personal-use build only. The font files are never committed to git.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
W="$(mktemp -d)"; cd "$W"
pip install --quiet lzfse
curl -sSL -o 7z.tar.xz https://github.com/ip7z/7zip/releases/download/24.09/7z2409-linux-x64.tar.xz
mkdir z && tar -xf 7z.tar.xz -C z
Z="$W/z/7zz"
CDN=https://devimages-cdn.apple.com/design/resources/download
curl -sSL -o SF-Pro.dmg $CDN/SF-Pro.dmg
python3 "$ROOT/Tools/sf/undmg.py" SF-Pro.dmg pro.img
mkdir pro && "$Z" x -y -opro pro.img >/dev/null
mkdir pro2 && "$Z" x -y -opro2 pro/SFProFonts.pkg >/dev/null
mkdir pro3 && "$Z" x -y -opro3 pro2/SFProFontsPackage.pkg >/dev/null
(cd pro3 && "$Z" x -y 'Payload~' >/dev/null)
F="$W/pro3/Library/Fonts"
curl -sSL -o SF-Mono.dmg $CDN/SF-Mono.dmg
mkdir mono && "$Z" x -y -omono SF-Mono.dmg >/dev/null
MP="$(find mono -name '*.pkg' -type f | head -1)"
mkdir mono2 && "$Z" x -y -omono2 "$MP" >/dev/null
MPL="$(find mono2 -name 'Payload*' -type f | head -1)"
mkdir mono3 && (cd mono3 && "$Z" x -y "$W/$MPL" >/dev/null || "$Z" x -y "$MPL" >/dev/null)
curl -sSL -o SF-Arabic.dmg $CDN/SF-Arabic.dmg
mkdir ar && "$Z" x -y -oar SF-Arabic.dmg >/dev/null
AP="$(find ar -name '*.pkg' -type f | head -1)"
mkdir ar2 && "$Z" x -y -oar2 "$AP" >/dev/null
APL="$(find ar2 -name 'Payload*' -type f | head -1)"
mkdir ar3 && (cd ar3 && "$Z" x -y "$W/$APL" >/dev/null)
[ -z "$(find ar3 -name 'SF-Arabic.ttf' | head -1)" ] && (cd ar3 && for f in $(find . -maxdepth 1 -type f); do "$Z" x -y "$f" >/dev/null 2>&1 || true; done)
ARF="$(find ar3 -name 'SF-Arabic.ttf' | head -1)"
A="$ROOT/TMessagesProj/src/main/assets/fonts"
cp "$F/SF-Pro-Text-Regular.otf"       "$A/rregular.ttf"
cp "$F/SF-Pro-Text-Medium.otf"        "$A/rmedium.ttf"
cp "$F/SF-Pro-Text-RegularItalic.otf" "$A/ritalic.ttf"
cp "$F/SF-Pro-Text-MediumItalic.otf"  "$A/rmediumitalic.ttf"
cp "$F/SF-Pro-Text-Bold.otf"          "$A/rextrabold.ttf"
cp "$ARF" "$A/sfarabic.ttf"
M="$(find mono3 -name 'SFMono-Regular.otf' | head -1 || true)"
[ -n "$M" ] && cp "$M" "$A/rmono.ttf" || echo "SF Mono not found, keeping stock mono"
ls -l "$A" | head -20
