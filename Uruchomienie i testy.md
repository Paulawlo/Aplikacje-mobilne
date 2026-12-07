# Uruchomienie i powtórzenie M7

1. Zainstaluj Android Studio, SDK35, platform-tools i JDK17. Otwórz folder milestone7 jako projekt Gradle. Ustaw Gradle JDK17. Android Studio tworzy lokalny `local.properties`; nie kopiuj ścieżek z komputera autorki.
2. Utwórz AVD API26 oraz API35, google_apis x86_64. Fizyczny telefon jest dodatkowym, niewykonanym sprawdzeniem.
3. Na Windows: `.\gradlew.bat testDebugUnitTest lintDebug assembleDebug`. Pierwszy build wymaga sieci. APK w `app/build/outputs/apk/debug/`.
4. Instalacja aktualizacji bez kasowania: `adb -s SERIAL install -r apk/Pingwinek-M7-RC1-debug.apk`. Używaj tej samej tożsamości podpisu i pakietu; nie odinstalowuj istniejącej aplikacji. APK ma podpis debug i służy wyłącznie do wewnętrznej demonstracji.
5. Testy destrukcyjne odseparuj: `.\gradlew.bat -PpenguinApplicationId=pl.edu.pwr.penguin.m7test assembleDebug assembleDebugAndroidTest`, zainstaluj oba APK na **oddzielnych** emulatorach. `adb -s SERIAL shell am instrument -w pl.edu.pwr.penguin.m7test.test/androidx.test.runner.AndroidJUnitRunner`.
6. `tools/ui_scenarios.py` ma zabezpieczenie dopuszczające tylko emulator-5582 i5584 i pakiet testowy. Uruchomienie czyści **jego** dane. Ustaw lokalną ścieżkę SDK w skrypcie przed odtworzeniem na innym komputerze. Surowe wyniki ML i zrzuty są w evidence/api26 iapi35.

## Firestore lokalny

Wymagane Node22+, Java21+ dla aktualnego emulatora Firestore (w wykonanym teście użyto Java24). W `tests/firestore`: `npm ci`. Z katalogu projektu: `testsirestore
ode_modules\.binirebase.cmd emulators:exec --only firestore --project demo-pingwinek-m7 "node --test tests/firestore/firestore.test.js"`.

Projekt z prefiksem demo- i port8180 dotyczą wyłącznie lokalnego emulatora. Testy reguł nie wymagają prawdziwych danych ani wysyłania e-maili.

## Firebase rzeczywisty

Projekt `pingwinek-c547c`, Firestore `(default)` w `europe-central2`, plan Spark. Zarejestrowano pakiet `pl.edu.pwr.penguin`, włączono anonimowy Auth i wdrożono reguły z backend/firestore.rules. `config/google-services.json` jest konfiguracją publicznego klienta, a nie kontem usługi.

CLI: `firebase login`, potem `firebase deploy --only firestore:rules --project pingwinek-c547c` — wyłącznie na uprawnionym koncie właściciela. Nie zapisuj tokenów logowania, haseł, plików kont usług ani .env do repozytorium. Skrypty administracyjne używają pamięci procesu i lokalnego cache CLI, nie przekazują tokenów argumentami powłoki.

`tools/cloud_trial.cjs` tworzy trzy jednorazowe konta anonimowe, własne dokumenty testowe i jedną grupę o prefiksie m7trial-. Sprawdza odczyty i odmowy zapisu przez REST z tokenami klientów. W finally usuwa wyłącznie własne fixtures oraz konta. Wynik w evidence/cloud-rules-trial.json. Do uruchomienia na innym komputerze trzeba dopasować ścieżkę lokalnie zainstalowanego Firebase CLI. **To nie jest test synchronizacji w APK.**

Nie wdrażano Cloud Functions ani płatnego planu. Aplikacja nie używa jeszcze SDK Firebase: wpisy pozostają lokalne i nie są wysyłane. Nie ma produkcyjnych kont testowych ani działających zaproszeń.
