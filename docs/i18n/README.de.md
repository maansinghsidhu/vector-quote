# VectorQuote: CAD & CNC Angebot

**VectorQuote** (`com.northfield.vectorquote`) ist eine kommerzielle, datenschutzfreundliche Offline-Android-App für Fertigungswerkstätten, CNC-Fräsen, CO2-/Faserlaser und Plasmaschneidetische.

## Hauptfunktionen
- **Hardware-beschleunigte CAD-Leinwand:** Prüfen Sie `.dxf`- und `.svg`-Dateien direkt aus E-Mail, WhatsApp oder lokalem Speicher.
- **Konturdiagnose:** Erkennt automatisch offene Schleifen, entfernt überlappende Duplikate und organisiert Schnitt-, Gravur- und Bohrebenen.
- **Trapezkinematik-Motor:** Berechnet die beschleunigungsbegrenzte Zykluszeit, Einstichzeiten und Schnittfugenkompensation.
- **Professionelle Pro-Werkzeuge:** Maßgeschneiderte PDF-Angebote mit Vektorminiaturen, sauberer DXF-Export, Chargennnesting und Skizzenanalyse via Gemini 2.5 Flash.

## Architektur & Build
- **Plattform:** Natives Kotlin, Jetpack Compose, Material 3, Room, DataStore und Glance Widgets.
- **Ziel-SDK:** `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, JDK 17.
