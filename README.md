# MHD Flight 0.7.0

Native Persian dashboard. FIDS Mashhad is the only flight source, loaded behind an opaque native interface. No alternate boards, external links, or public-facing WebView activity. Four flight categories, foreground 60-second refresh, search, airline selector (all, recognized Iranian carriers, individual airlines present in the selected FIDS table). Airline aliases are local and conservative, not a live authoritative airline registry. Unknown carriers remain visible under all airlines and can be individually selected. Selected filter persists across refresh and category changes; individual options reflect the current category. No fabricated rows or API claim. Real device connectivity and live FIDS extraction remain unverified. Synthetic tests only. Passenger information, not operational flight decisions.

Build: JDK 17, Android SDK 35, Gradle 8.9, AGP 8.7.3. gradle :app:assembleDebug. Debug signing only.
