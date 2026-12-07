# Raport testów i decyzja odbioru M7

Data: 5 grudnia 2026. APK: 0.3.0-rc1, versionCode3, pakiet pl.edu.pwr.penguin. Jest to **wewnętrzny kandydat debug do testów lokalnych**, bez podpisu produkcyjnego i bez gotowości Google Play.

## Decyzja

**Pełne MVP nie może zostać odebrane.** Zakończono opisane testy lokalne i reguły dostępu; brak natywnego klienta Firebase, zaproszeń i zaufanego backendu uniemożliwia wymagany scenariusz pary oraz prawdziwy test synchronizacji konfliktów. Powrót sieci nie wysyła outboxu. Funkcje grupowe nie są symulowane jako działające. Kolejne blokery i dokładne statusy F1–F25: Rejestr usterek.md i Macierz wymagań.csv.

## Wykonane sprawdzenia

| Obszar | Wynik | Dowód i granice |
|---|---|---|
| JUnit | 17/17 | evidence/junit; punkty, progi, PaperPolicy, przypomnienia, harmonogramy. |
| Android API26 | 15/15 | evidence/instrumentation-api26.txt; Room, migracja, duplikaty, transakcja, model, zegar. |
| Android API35 | 15/15 | evidence/instrumentation-api35.txt; taki sam zestaw na nowszej platformie. |
| UI API26 | 20/20 punktów kontrolnych | evidence/api26/results.json; ostatni dialog przy dużym tekście powtórzony osobno po poprawce przewijania testu. API26 nie wyświetla runtime zgody POST_NOTIFICATIONS. |
| UI API35 | 21/21 punktów kontrolnych | evidence/api35/results.json; także odmowa/udzielenie zgody. Końcowe scenariusze wykonano osobno po przewinięciu do komunikatu odmowy. |
| Model bez sieci | 1/1 test na obu API, po12 obrazów | model-offline-test.txt i ml-evaluation.jsonl. Przed analizą potwierdzono Active default network:none; zapis stanu w offline-connectivity.txt. |
| Firestore Emulator | 12/12 | evidence/firestore-local-clean.txt; dane własne, partner, obcy, członkostwo, fałszywe i równoczesne zapisy. Wycinek TAP oczyszczono z diagnostyki środowiska. |
| Prawdziwy Firestore | 8/8 | evidence/cloud-rules-trial.json; dwa konta członków i jedno obce, REST klienta, dane próbne usunięte. Odczyty członków równoczesne i identyczne; nie jest to synchronizacja aplikacji. |
| Build i Android Lint | sukces, 0 błędów;15 ostrzeżeń | final-build.txt i evidence/lint; głównie przypięte starsze zależności, migracja KAPT→KSP, reguły eksportu danych i locale. Brak masowej aktualizacji bibliotek podczas regresji. |
| Aktualizacja emulatora użytkowniczki | wszystkie wiersze bez zmian | upgrade-preserved.json:3 nawyki,3 wpisy,3 operacje oczekujące,0 metadanych zdjęć przed i po. Nie czyszczono danych. |

Środowisko: Windows, JDK17/Gradle8.10, SDK35, Kotlin/Compose, emulatory Google APIs x86_64 API26 iAPI35; mały ekran320dp, font_scale1.8. Testy reguł: Node22.17, Firebase CLI15.37, Firestore Emulator1.22 z Java24. Emulatory testowe mają odrębny pakiet pl.edu.pwr.penguin.m7test; emulator użytkowniczki ma pakiet główny.

## Co naprawiono

Odświeżanie daty przed zapisem i walidacją oraz zastosowanie celu od poniedziałku; draft ankiety i motywacji po cofnięciu; ekran startowy na małej wysokości; układ filtrów przy dużym tekście. Szczegóły odtworzenia i powiązania z testami zawiera rejestr usterek. Poprawiono też założenia fixture częściowego katalogu i automatyzację przewijania; nie klasyfikowano błędu shell svc Wi-Fi jako awarii aplikacji.

## Próba usługi Firebase

Rzeczywisty projekt pingwinek-c547c, Firestore europe-central2, anonimowy Auth, plan Spark. Wdrożone reguły: prywatny odczyt właściciela, publiczny odczyt członka, wszystkie zapisy klienta zabronione. Test stworzył trzy jednorazowe konta i izolowane fixtures; cleanup:true potwierdza ich usunięcie. Nie wdrażano płatnych usług ani backendu. Publiczny JSON aplikacji znajduje się w config/, ale nie jest podłączony do natywnego SDK.

## ML — ograniczenia

Załączono historyczne wyniki i źródła M6 w ml-m6/. Walidacja6 zdjęć:1/3 Paper zaakceptowany,2 niepewne,0/3 fałszywych akceptacji negatywów. Próg0.75 wybrany na oddzielnej kalibracji. Nowe surowe pomiary offline obu API dołączono osobno. Model nie rozpoznaje etykiety Book, nie liczy stron ani nie dowodzi wykonania nawyku. Działa ręczny zapis ze statusem bez weryfikacji zdjęciem.

## Niewykonane i otwarte

Pełny przepływ dwóch urządzeń/kont, tworzenie pary, rzeczywiste wysłanie kolejki, rozstrzygnięcie konfliktu i autorytatywny wspólny stan — blokadaO01. Brak pełnego cyklu zdrowia/śmierci, propozycji po14dniach, automatycznej progresji, dodatkowego dnia oraz dni bez wpisu w historii. Nie wykonano testu fizycznego telefonu ani scenariusza rzeczywistego braku aplikacji aparatu (ścieżka błędu jest w kodzie). Nie zmierzono oszczędzania energii przez producenta ani dostarczenia codziennego powiadomienia po wielogodzinnym Doze; test próbnego powiadomienia i test reguły przypominania nie dowodzą tego terminu.

Nie ma podstaw do podpisania akceptacji pełnego M7. Następny etap M8 dostarcza dokumentację, slajdy i lokalne demo tego stanu, z jawnym wskazaniem blokad. Instrukcja wymaga jeszcze wykonania przez inną osobę.
