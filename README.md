# Phone-X-Cleaner by Definitive Solution

Čistič úložiště pro Android (vyladěno pro Samsung Galaxy Z Flip 3). Bez reklam, bez internetu, nic se neodesílá.

## Co umí (verze 0.2)
- **Přehled úložiště**: kolik je obsazeno a co zabírá místo (fotky, videa, dokumenty, APK…).
- **Duplicity**: najde soubory se stejným obsahem, i když se jmenují jinak. V každé skupině nechá jednu kopii.
- **Velké soubory**: nad 50 MB, od největšího.
- **Staré soubory**: neupravené déle než rok.
- **Odpad**: instalační APK, dočasné a nedokončené soubory, logy, mezipaměť náhledů, prázdné složky.
- **Koš**: smazané soubory zůstanou 30 dní ve skryté složce `.PhoneXCleaner` a jdou obnovit. Nebo je jde smazat rovnou natrvalo.
- **Náhled před smazáním**: klepnutím na náhled se otevře fotka (s přiblížením) nebo se přehraje video. Přímo v náhledu jde soubor označit ke smazání nebo ponechat, případně otevřít v jiné aplikaci.
- **Mezipaměť aplikací**: celková velikost, největší „žrouti“ a vymazání mezipaměti všech aplikací jedním klepnutím (systémové okno Androidu).
- **Nepoužívané aplikace**: aplikace nespuštěné 60+ dní s velikostí a odinstalací; předinstalované aplikace Samsungu jde vypnout.
- **Baterie a rychlost**: stav, teplota a nabíjecí cykly baterie, aplikace nejdéle na obrazovce za 7 dní a doporučení pro One UI s přímými odkazy do nastavení.

Aplikace záměrně nemá tlačítko „zrychlit / vyčistit RAM“: ukončování procesů Android nezrychlí a baterii spíš škodí.

## Instalace do telefonu
1. Otevři v telefonu stránku **Releases** tohoto repozitáře a stáhni `Phone-X-Cleaner.apk` z nejnovější verze.
2. Telefon se zeptá, jestli povolit instalaci z prohlížeče: povol.
3. Po spuštění klepni na **Povolit přístup** a zapni „Povolit přístup ke správě všech souborů“.
4. Pro mezipaměť, aplikace a baterii povol ještě **přístup k údajům o využití** (aplikace tě tam navede).

Nové verze jdou nainstalovat přes starou, data zůstanou.

## Sestavení
APK sestavuje a testuje GitHub Actions při každém pushi, zatím bez podpisu.
Lokálně: `./gradlew assembleDebug` (potřeba Android SDK a JDK 17).

Kotlin, Jetpack Compose, minSdk 30 (Android 11+).

## Vydání nové verze
Zvyš `versionCode` a `versionName` v `app/build.gradle.kts` a nahraj do `main`.
GitHub Actions APK podepíše a vytvoří značku `v<verze>` a vydání. Už vydanou verzi nepřepisuje.

Podpisový klíč není v repozitáři. Je v tajných hodnotách `PXC_KLIC` a `PXC_HESLO`
prostředí `vydani` (Settings → Environments). Bez nich se vydání přeskočí.
Verze do 0.2.0 podepisoval klíč, který byl veřejně v repozitáři. Přechod na nový dokládá
`podpis/rodokmen.bin`, takže aktualizace jde nainstalovat přes starou verzi.

SHA-256 otisk podpisového certifikátu od verze 0.2.1:
`811a1ee7d1fd2f584d2f09177005e0d90a2a074e7885c2fdd5201cce8dcd0ac2`

Pravidla pro změny konfigurace jsou v [.github/SECURITY.md](.github/SECURITY.md).
