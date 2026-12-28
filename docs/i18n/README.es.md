# VectorQuote: Cotizador CAD y CNC

**VectorQuote** (`com.northfield.vectorquote`) es una aplicación de Android comercial, offline y centrada en la privacidad para talleres de fabricación, fresadoras CNC, láseres de CO2/fibra y mesas de plasma.

## Características Principales
- **Lienzo CAD con aceleración por hardware:** Inspecciona archivos `.dxf` y `.svg` directamente desde el correo, WhatsApp o almacenamiento local.
- **Diagnóstico de contornos:** Detecta automáticamente bucles abiertos, elimina duplicados superpuestos y organiza capas de corte, grabado y taladrado.
- **Motor de cinemática trapezoidal:** Calcula el tiempo de ciclo limitado por aceleración, pausas de perforación y compensación de kerf.
- **Herramientas profesionales Pro:** Cotizaciones PDF personalizadas con miniaturas vectoriales, exportación de DXF limpios, anidamiento de lotes y análisis de bocetos mediante Gemini 2.5 Flash.

## Arquitectura y Compilación
- **Plataforma:** Kotlin nativo, Jetpack Compose, Material 3, Room, DataStore y Widgets Glance.
- **SDK Objetivo:** `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, JDK 17.
