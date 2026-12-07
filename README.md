# Pingwinek

Aplikacja Android wspierająca nawyki czytania, snu i ruchu. Wersja **0.5.0-groups** łączy lokalne wyniki i OCR ze wspólnymi grupami oraz zaproszeniami kodem i QR.

**[Otwórz demonstrację](https://pingwinek-c547c.web.app)** · **[Zapisz się do testów Androida](https://appdistribution.firebase.dev/i/388515ffe74bed29)** · **[Zobacz aktualny kod](https://github.com/Paulawlo/Aplikacje-mobilne/tree/milestone7)**

## Co działa

- Onboarding, wybór sposobu motywowania i ponowne dopasowanie celów bez usuwania historii.
- Nawyki, dni tygodnia, codzienne wyniki, punkty częściowe, edycja i archiwizacja.
- Lokalny OCR zdjęć stron oraz podsumowań snu i kroków; wybór wyniku i potwierdzenie dnia.
- Konta e-mail/hasło, nazwa w grupie, grupy do czterech osób i role administratorów.
- Jednorazowe zaproszenia ważne 24 godziny: kod, QR i link otwierający aplikację lub demonstrację.
- Historia w Room, tryb dzień/noc i codzienne przypomnienia tylko o brakujących wpisach.

Dokładne wyniki, zdjęcia i tekst OCR pozostają lokalne. Grupy udostępniają członkostwo i nazwy osób. **Wspólne rozliczanie punktów, cykl życia pingwinka i synchronizacja prywatnych wpisów wymagają dalszej implementacji.**

Firebase pozostaje na planie Spark, z wyłączonymi rozliczeniami. Demonstracja HTML korzysta z przykładowego OCR i przykładowej grupy, bez dostępu do danych Androida. APK do testów jest dostępne przez Firebase App Distribution; pliki instalacyjne i lokalne narzędzia nie trafiają do historii Gita.

## Uruchomienie Androida

Gałąź `main` zawiera przegląd projektu i makiety do udostępniania. Aktualna aplikacja znajduje się na gałęzi **`milestone7`**.

```bash
git clone --branch milestone7 https://github.com/Paulawlo/Aplikacje-mobilne.git
cd Aplikacje-mobilne
```

Otwórz projekt w Android Studio, wybierz JDK 17 i Android SDK 35. Uruchom konfigurację `app` na urządzeniu lub emulatorze z API 26 lub nowszym.

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

Na macOS/Linux użyj `./gradlew`. Lokalna konfiguracja SDK należy do `local.properties`, który jest pomijany przez Git. Hasła, klucze serwisowe i klucze podpisujące nie są częścią repozytorium. Publiczna konfiguracja klienta Firebase nie daje uprawnień administracyjnych; dostęp do danych kontrolują reguły Firestore.

## Etapy projektu

| Gałąź | Zawartość |
| --- | --- |
| [work-plan](https://github.com/Paulawlo/Aplikacje-mobilne/tree/work-plan) | Plan pracy i założenia |
| [milestone0](https://github.com/Paulawlo/Aplikacje-mobilne/tree/milestone0) | Pomysł i problem |
| [milestone1](https://github.com/Paulawlo/Aplikacje-mobilne/tree/milestone1) | Wymagania i uzgodnienia produktu |
| [milestone2](https://github.com/Paulawlo/Aplikacje-mobilne/tree/milestone2) | Architektura i model danych |
| [milestone3](https://github.com/Paulawlo/Aplikacje-mobilne/tree/milestone3) | Prototyp UX, onboarding i kierunek wizualny |
| [milestone4](https://github.com/Paulawlo/Aplikacje-mobilne/tree/milestone4) | Reguły nawyków i testy domenowe |
| [milestone5](https://github.com/Paulawlo/Aplikacje-mobilne/tree/milestone5) | Pierwsza aplikacja lokalna i prototyp wyników |
| [milestone6](https://github.com/Paulawlo/Aplikacje-mobilne/tree/milestone6) | ML Kit, aparat/galeria, zestaw prób i natywne przepływy |
| [milestone7](https://github.com/Paulawlo/Aplikacje-mobilne/tree/milestone7) | Aktualny Android 0.5: OCR, konta, grupy i zaproszenia |
| [milestone8](https://github.com/Paulawlo/Aplikacje-mobilne/tree/milestone8) | Dokumentacja końcowa, UML, studia przypadków i prezentacja |

## Weryfikacja

Aktualna wersja: 30 testów jednostkowych, 15 testów reguł grup, próby rzeczywistej usługi na dwóch kontach, 9 kontroli interfejsu na emulatorach API 26/API 35 oraz 19 kontroli demonstracji i onboardingu. Aktualizacja emulatora zachowała wszystkie 6 nawyków i 6 wpisów. Szczegóły, ograniczenia i wyniki wcześniejszych wersji znajdują się w [raporcie grup](https://github.com/Paulawlo/Aplikacje-mobilne/blob/milestone7/Grupy%20i%20zaproszenia.md), `groups/evidence/`, `ocr/` i `ml-m6/` na gałęzi milestone7.

Dokumentacja i PDF z M8 opisują stan 0.4 z późniejszym aneksem 0.5. Nie stanowią potwierdzenia ukończenia całego MVP. [Historia funkcji](CHANGELOG.md) porządkuje wdrożone etapy.

## Prototypy

Otwórz [wybór prototypów](prototyp-do-udostepnienia/index.html) lokalnie albo skorzystaj z [opublikowanego Trybu demonstracyjnego](https://pingwinek-c547c.web.app). Samodzielne pliki HTML dla M3, M5, M6 oraz najnowsza demonstracja znajdują się w `prototyp-do-udostepnienia/`.
