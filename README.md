# MHD Flight 0.3.0

Android prototype with Persian dashboard and official/alternative flight boards. No simulated flight rows. The independent board requires an authorized HTTPS JSON feed; live data and device connectivity are not verified. Third-party completeness and timeliness are not guaranteed. Passenger information only, not for operational flight decisions.

Build with JDK 17, Android SDK 35, Gradle 8.9, Android Gradle Plugin 8.7.3: gradle :app:assembleDebug. Debug APK is not a production release.

Data contract: an authorized HTTPS endpoint returns JSON with updatedAt (ISO-8601 timestamp with timezone) and flights array. Rows require kind (arrival-domestic, departure-domestic, arrival-international, departure-international), flightNumber, airline, city, scheduled (HH:mm Iran local time), status; optional actual, airlineCode, aircraft, registration. Allow CORS origin https://mhdflight.local. Never embed API keys in the app. No official direct API is verified.

Version 0.3: default arrival/departure buttons open Asemanjoo public boards directly in the existing browser activity. The official board and other sources remain available. Domestic/international filters appear only after a compatible authorized feed responds. No scraping or redistribution of Asemanjoo rows. Public boards may be incomplete or delayed; no operational use. Device connectivity not verified.
