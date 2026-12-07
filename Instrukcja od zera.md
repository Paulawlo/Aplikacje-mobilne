# Od pustego środowiska do demonstracji

Aktualne APK: milestone7/apk/Pingwinek-0.4.0-OCR-debug.apk. Źródła w milestone7; szczegóły aktualizacji w OCR — instrukcja i ograniczenia.md.

## Wymagane narzędzia

Android Studio z SDK35, platform-tools, Android Emulator; JDK17 dla Gradle. Wrapper projektu pobiera Gradle8.10. Node22+ i Java21+ tylko do testów Firestore; w wykonaniu użyto Node22.17 i Java24. Potrzebne miejsce na SDK, dwie maszyny wirtualne i cache Gradle. Pierwsze budowanie oraz instalacja narzędzi wymagają sieci.

1. Skopiuj folder milestone7 w miejsce lokalne, otwórz w Android Studio i ustaw Gradle JDK17. SDK wskaż w IDE; nie kopiuj cudzego local.properties. Uruchom Gradle Sync.
2. Device Manager → Create device. Utwórz API26 i API35 z Google APIs. Dla podstawowego demo wystarczy jeden emulator. Dwa urządzenia nie zapewniają grup bez brakującego backendu.
3. Z terminala projektu: `.\gradlew.bat testDebugUnitTest lintDebug assembleDebug` albo Run w Android Studio. APK to wewnętrzny debug, nie wydanie Google Play.
4. Instalując nad wcześniejszą wersją użyj tego samego klucza i `adb install -r`; nie używaj uninstall ani Clear storage. Na innym komputerze klucz debug może się różnić — wtedy istniejącej instalacji nie da się bezpiecznie nadpisać; nie kasuj jej historii. Użyj oddzielnego emulatora/pakietu testowego.
5. Przy pierwszym uruchomieniu: Rozpocznij → sposób motywacji → ankieta → trzy propozycje → Zapisz mój plan. Dane w APK pozostają po restarcie.
6. Przy czytaniu wpisz liczbę stron, wybierz zdjęcie aparatem lub galerią. Niepewny wynik pozwala ponowić próbę lub zapisać ręcznie. Aktualny OCR odczytuje tekst; przy śnie/krokach wybierz propozycję i potwierdź dzień. Nie potwierdza autentyczności ani przeczytania. Liczba stron jest deklarowana. Testowy korpus z licencjami: M6/testy-ml; nowe pomiary M7/evidence.
7. Ustawienia → przypomnienia. Android13+: zezwól na powiadomienia lub sprawdź komunikat odmowy. Ustaw godzinę i Wyślij próbne przypomnienie. Realny harmonogram może się opóźnić przez oszczędzanie energii.

## Firebase bez sekretów

Istniejący projekt: `pingwinek-c547c`, pakiet `pl.edu.pwr.penguin`, Firestore europe-central2, anonimowe logowanie. Administrator uruchamia `firebase login`; dane dostępu pozostają w lokalnym cache CLI. Nie przekazywać nikomu haseł ani pliku konta usługi. Publiczna konfiguracja klienta w M7/config/google-services.json ma identyfikatory aplikacji; nie nadaje uprawnień administracyjnych.

Na własnym, nowym projekcie: utwórz projekt w konsoli, zaakceptuj warunki samodzielnie, włącz Authentication → Anonymous, utwórz bazę Firestore w uzgodnionym regionie, zarejestruj aplikację Android. Wdróż reguły M7/backend przez Firebase CLI na właściwy ID projektu. Nie włączaj trybu otwartych reguł ani rozliczeń tylko po to, aby ominąć niedokończoną integrację.

Obecna aplikacja nie dołącza SDK ani pluginu google-services; samo włożenie JSON do app/ nie uruchamia grup. Konta użyte do testu chmury były tymczasowe i usunięte; nie ma utrzymywanych loginów do demo grupowego. Przygotowanie działających kont i pełnego demo wymaga ukończenia backendu oraz klienta.

## Kontrola drugiej osoby — do wykonania

Osoba nieuczestnicząca w konfiguracji wykonuje punkty1–7 na czystym środowisku, zapisuje wersje narzędzi, przeszkody i wynik. Formularz: data ___, urządzenie/API ___, build ___, wynik ___, uwagi ___. **Dotąd niewykonane.**
