# Quran Font Licenses

Place OFL-licensed `.ttf` font files in `core/design/src/main/res/font/` with lowercase names:
- `amiri_quran_regular.ttf` (Amiri Quran, Uthmani script)
- `indopak_nastaleeq.ttf` (IndoPak Nastaleeq, South Asian script)

Copy each font's OFL license file into this directory (`core/design/src/main/assets/licenses/`)
next to it. Neither the iOS repo (`Packages/NoorKit/Sources/NoorDesign/Resources/Fonts/`) nor
the web repo (`apps/web/public/fonts/`) ships `.ttf` binaries with license files yet, so
`QuranTypography` falls back to `FontFamily.Serif` until the licensed `.ttf` files are added.
