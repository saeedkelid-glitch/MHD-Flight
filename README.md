# MHD Flight 0.3.0

Android prototype with Persian dashboard and official/alternative flight boards. No simulated flight rows. The independent board requires an authorized HTTPS JSON feed; live data and device connectivity are not verified. Third-party completeness and timeliness are not guaranteed. Passenger information only, not for operational flight decisions.

Build with JDK 17, Android SDK 35, Gradle 8.9, Android Gradle Plugin 8.7.3: gradle :app:assembleDebug. Debug APK is not a production release.

Data contract: an authorized HTTPS endpoint returns JSON with updatedAt (ISO-8601 timestamp with timezone) and flights array. Rows require kind (arrival-domestic, departure-domestic, arrival-international, departure-international), flightNumber, airline, city, scheduled (HH:mm Iran local time), status; optional actual, airlineCode, aircraft, registration. Allow CORS origin https://mhdflight.local. Never embed API keys in the app. No official direct API is verified.

Version 0.3: default arrival/departure buttons open Asemanjoo public boards directly in the existing browser activity. The official board and other sources remain available. Domestic/international filters appear only after a compatible authorized feed responds. No scraping or redistribution of Asemanjoo rows. Public boards may be incomplete or delayed; no operational use. Device connectivity not verified.

Version 0.4: FIDS opens first in an in-app WebView at the canonical Mashhad URL visible in the user's browser screenshot. Legacy URL and alternative boards remain selectable. The FIDS site supplies its own four categories. Manual refresh avoids resetting the site's category. Optional local diagnostic copies label counts, ancestor tag names and same-origin fetch/XHR paths (no query strings, cookies, headers or response data) to clipboard; nothing is sent automatically. API integration and live WebView operation are not verified.

Version 0.5: optional native card view reads the currently visible public FIDS tables from the on-device WebView. Select the category in FIDS first, then tap the custom display button. The reader matches Persian column headers, skips hidden tables/rows, and preserves raw scheduled times and statuses. Search and Taban filter are local. The displayed read time is not the source update time. No external API or server, no automatic data export. Synthetic tests only; real table compatibility requires device testing. If extraction fails, use the official board. Domestic/international is not inferred from city names.
