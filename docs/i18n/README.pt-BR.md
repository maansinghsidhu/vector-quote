# VectorQuote: Cotação CAD e CNC

O **VectorQuote** (`com.northfield.vectorquote`) é um aplicativo Android comercial, offline e focado em privacidade para oficinas de fabricação, routers CNC, lasers de CO2/fibra e mesas de plasma.

## Principais Recursos
- **Tela CAD com aceleração de hardware:** Inspecione arquivos `.dxf` e `.svg` diretamente do e-mail, WhatsApp ou armazenamento local.
- **Diagnóstico de contornos:** Detecta automaticamente loops abertos, remove duplicados e separa camadas de corte, gravação e furação.
- **Motor de cinemática trapezoidal:** Calcula o tempo de ciclo limitado por aceleração, pausas de perfuração e compensação de kerf.
- **Ferramentas profissionais Pro:** Cotações em PDF personalizadas com miniaturas, exportação de DXF limpos, anidamento de lotes e análise de esboços via Gemini 2.5 Flash.

## Arquitetura e Compilação
- **Plataforma:** Kotlin nativo, Jetpack Compose, Material 3, Room, DataStore e Widgets Glance.
- **SDK Alvo:** `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, JDK 17.
