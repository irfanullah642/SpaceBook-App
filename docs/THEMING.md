# Theming and typography

## One setting
`Settings > Look` (Phone / Light / Dark, stored as `AppState.themeMode`, default Dark) is the only theme setting.
The header's sun/moon button changes the same setting (`HeaderLook.onChoose`, set in `MainActivity`).
`SpaceBookTheme` (ui/theme/Theme.kt) resolves it to dark/light and calls `HeaderLook.sync`, so the header, `tc()/tf()/tx()/ti()`
and the website pages inside the app (`html.sb-light`) all follow the same value.

## Colours: which helper to use
| Screen was drawn... | Use |
|---|---|
| on Material (`MaterialTheme.colorScheme.*`) | nothing, it follows the theme |
| dark navy first (most of the app) | `tc()` for surfaces, `tf()` for text, `tx()` when unsure (ui/theme/SbTone.kt) |
| light first (white cards, slate ink) | `ti()` for surfaces, borders and ink; `tl(light, dark)` for a mid-tone that must be picked by hand |
| a gradient hero or a coloured button | plain `Color(...)`: it is meant to look the same in both looks |

Palette `val`s that use these helpers must be getters (`val X: Color get() = ti(...)`), never a stored value, or they will not change when the look changes.

## Website pages
`SbWebView` injects the website's `sb-theme-light.css` and toggles `html.sb-light`. Pages the website only draws light (Ask SpaceBook)
get the app's own `assets/app_dark.css` while the look is dark.

## Typography
Poppins (Regular, Medium, SemiBold, Bold; SIL Open Font License, see `docs/licenses/Poppins-OFL.txt`) in `res/font`, set as `SbFont`
in `ui/theme/Theme.kt`: it is the family of every Material text style and, through `ProvideTextStyle`, of any plain `Text`.
`SbBaseText` gives a tight 1.25 line height (Poppins is taller than the system font; fixed-height tiles depend on it).
ExtraBold and Black fall back to Bold. Urdu/Arabic keep the system font; Qur'anic ayat keep Amiri (`QuranFont`).
