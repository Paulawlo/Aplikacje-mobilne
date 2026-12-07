> Publikacja GitHub: pliki APK i lokalne narzędzia pozostają poza Gitem. Aktualną wersję testową pobierzesz przez [Firebase App Distribution](https://appdistribution.firebase.dev/i/388515ffe74bed29); wcześniejsze wersje możesz zbudować ze źródeł. `SHA256SUMS.txt` obejmuje pliki danego commita, bez samego manifestu.

> Aktualizacja0.5.0-groups: działające konta e-mail, grupy do4 osób, jednorazowe zaproszenia kodem/QR, publiczny Tryb demonstracyjny i zapis do testów. Najnowsze APK: [Pingwinek0.5.0](apk/Pingwinek-0.5.0-grupy-debug.apk). Instrukcja i aktualne ograniczenia: [Grupy i zaproszenia](Grupy%20i%20zaproszenia.md). [Demonstracja](https://pingwinek-c547c.web.app) · [Testy aplikacji](https://appdistribution.firebase.dev/i/388515ffe74bed29). Poniższe opisy wersji0.4 i RC1 są historyczne. Pełne rozliczanie punktów i synchronizacja prywatnych wpisów nadal nie są wdrożone.

> Aktualizacja OCR: bieżący kod aplikacji ma wersję0.4.0-ocr. Najnowsze APK: apk/Pingwinek-0.4.0-OCR-debug.apk. Instrukcja: OCR — instrukcja i ograniczenia.md. Nowe wyniki i ograniczenia: ocr/Raport OCR.md. Poniższe wyniki M7, macierz i kandydat0.3.0-rc1 są historyczne; oryginalne źródła zachowano w archive/Pingwinek-M7-RC1-source.zip. Grupy i synchronizacja nadal nie są wdrożone.

# Pingwinek — milestone 7

Wersja 0.3.0-rc1, kandydat do **lokalnych testów**, Android API 26–35. Projekt jest samodzielny: otwórz ten folder w Android Studio. APK: `apk/Pingwinek-M7-RC1-debug.apk`.

**Ocena pełnego MVP: nieprzyjęte.** Lokalne przepływy działają; natywne konta, zaproszenia, wysyłanie kolejki i wspólny stan pingwinka nie są zaimplementowane. Nie ma możliwości pokazania pełnego scenariusza pary w tej wersji. Skonfigurowanie Firebase nie zastępuje integracji aplikacji.

- `Raport testów M7.md`: zakres, wyniki, ograniczenia i kryteria odbioru.
- `Macierz wymagań.csv`: scenariusz i rzeczywisty wynik dla F1–F25 i wymagań niefunkcjonalnych.
- `Rejestr usterek.md`: poprawki oraz otwarte blokery.
- `Uruchomienie i testy.md`: odtworzenie sprawdzeń.
- `evidence/`: raporty automatyczne i zrzuty; bez tokenów, haseł i kopii prywatnej bazy.
- `backend/firestore.rules`: wdrożone reguły odczytu; zapisy klienta celowo zabronione, do czasu implementacji zaufanego backendu.
- `config/google-services.json`: publiczna konfiguracja aplikacji Android, obecnie **niepodłączona do Gradle/SDK**. Nie zawiera klucza konta usługi.

Oryginalny emulator użytkowniczki aktualizowany przez `adb install -r`, bez czyszczenia danych. Testy destrukcyjne wyłącznie w pakiecie `pl.edu.pwr.penguin.m7test` na oddzielnych emulatorach.
