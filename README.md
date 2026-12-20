# MHD Flight 0.8.0

Native Persian dashboard. FIDS Mashhad is the only flight source, loaded behind an opaque native interface. No alternate boards, external links, or public-facing WebView activity. Four flight categories, foreground 60-second refresh, search, airline selector (all, recognized Iranian carriers, individual airlines present in the selected FIDS table). Airline aliases are local and conservative, not a live authoritative airline registry. Unknown carriers remain visible under all airlines and can be individually selected. Selected filter persists across refresh and category changes; individual options reflect the current category. No fabricated rows or API claim. Real device connectivity and live FIDS extraction remain unverified. Synthetic tests only. Passenger information, not operational flight decisions.

Build: JDK 17, Android SDK 35, Gradle 8.9, AGP 8.7.3. gradle :app:assembleDebug. Debug signing only.

Version 0.8: iOS-inspired fixed light theme, grouped gray background, white rounded flight cards, blue selected categories, rounded search and airline controls, status chips, subtle transitions. FIDS reader, category selection and airline classification unchanged. The UI is an interpretation of the selected reference style, not a pixel-identical reproduction. Device rendering and live data still require verification.
