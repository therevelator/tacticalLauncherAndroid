# Tactical OS — Military / Rugged Android Launcher

Un **launcher Android complet** (APK instalabil, fără root, fără aplicații plătite gen KLWP/Nova) care arată exact ca tema **Military** din IronGate Drive:

- **Tablă olive vopsită** (`#5A5F4C` → `#484D3D` → `#383C30`) cu muchii tesite și **șuruburi** în colțuri
- **Panouri încastrate** (`#1F231A`, margine `#14170F`, chenar `#868A74`)
- **Busolă tactică live** cu cadran circular (`#2C3327` → `#141810`), bezel metalic și grilă verde
- **Ceas digital mare** + dată + nivel baterie + orientare (HDG)
- **Buton de lanternă cu dungi galbene hazard** (`#C9973A`), inspirat din butonul `REC` din tema Military
- **Listă / grid de aplicații** în cutii tactile cu căutare rapidă + shortcut-uri la **Telefon** și **Cameră**

## Cum generezi APK-ul instalabil

### Varianta 1: GitHub Actions (fără să instalezi Android Studio)
1. Creează un repo nou pe GitHub (ex. `tactical-launcher`).
2. Copiază conținutul acestui folder acolo și fă `push` pe `main`.
3. Intră în tab-ul **Actions** → descarcă artifact-ul **`TacticalLauncher-APK`** (`app-debug.apk`).
4. Trimite APK-ul pe telefon, instalează-l și apasă **Home** → alege **Tactical OS** → *Always*.

### Varianta 2: Android Studio
1. Deschide acest folder cu **Open** în Android Studio.
2. Așteaptă Gradle Sync.
3. **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
