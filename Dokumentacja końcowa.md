> Aktualizacja0.5.0 — 6 grudnia 2026: konta e-mail, członkostwo grup, role i zaproszenia kodem/QR działają w Androidzie i Firebase. [Aktualny raport oraz ograniczenia](../milestone7/Grupy%20i%20zaproszenia.md), [publiczna demonstracja](https://pingwinek-c547c.web.app), [zapis do testów](https://appdistribution.firebase.dev/i/388515ffe74bed29). Wspólne rozliczanie punktów i synchronizacja prywatnych wyników nadal wymagają dalszego etapu. Poniższe materiały M8, diagramy i PDF opisują poprzedni stan0.4; informacje o całkowitym braku grup należy czytać jako historyczne. Bieżące źródła i APK znajdują się w milestone7.

# Pingwinek — dokumentacja końcowa

Stan: 5 grudnia 2026, aplikacja 0.4.0-ocr. Historyczny raport M7 dotyczy 0.3.0-rc1; aktualizacja OCR ma osobny raport w milestone7/ocr/. Dokument opisuje wykonane prace i oddziela je od uzgodnionego, lecz niezaimplementowanego zakresu.

## Problem, użytkownik i zakres

Aplikacja wspiera osobę budującą regularność czytania, snu i chodzenia. Ankieta dopasowuje punkt wyjścia, lista nawyków pokazuje bieżący dzień, a pingwinek pełni rolę maskotki. Zaplanowane wspólne dbanie o pingwinka ma wspierać znajomych, jednak w aktualnym APK pozostaje niewdrożone.

Wykonany zakres: onboarding i jego ponowienie bez usuwania historii; motywacja wspierająca lub konkretna; cele i dni tygodnia; dodawanie, edycja i archiwizacja nawyku; jeden wpis na nawyk/dzień; punkty częściowe; historia wpisów; aparat i galeria dla wszystkich trzech rodzajów nawyków; lokalne odczytywanie tekstu i wyników ze zdjęcia; ręczny zapis; tryb dzień/noc; codzienne przypomnienia z wyborem godziny; SQLite i trwała kolejka oczekujących operacji. Po odświeżeniu prototypu HTML dane znikają, natywna aplikacja zachowuje je w Room — to świadoma różnica środowisk.

Wymagania F1–F25 z M1 i niefunkcjonalne oceniono szczegółowo w `../milestone7/Macierz wymagań.csv`. Pełne MVP obejmuje także grupę, zaproszenia, synchronizację, wspólny cykl życia, propozycję czwartego nawyku i automatyczny rozwój celów. Tych funkcji aktualny kod nie realizuje. W M6 analizę zawężono do Paper. Aktualizacja0.4 dodaje prawdziwy OCR tekstu oraz propozycje snu/kroków z podsumowań, zatwierdzane przez użytkownika. Liczba przeczytanych stron nadal jest deklarowana.

## Przebieg wykonanych prac

| Etap | Wykonane elementy i źródło |
|---|---|
| M0–M1 | Sformułowanie problemu i zakresu; pytania produktowe; wymagania i wielokrotne doprecyzowanie punktów, harmonogramów, tolerancji i grup. Źródła w folderach milestone0 i milestone1. |
| M2 | Architektura, model danych, granice prywatności i reguły Firestore; lokalne testy reguł. |
| M3 | Pierwszy interaktywny prototyp: onboarding, plan nawyków i ekrany aplikacji; sesja bez konta. |
| M4–M5 | Rozwinięcie nawyków i danych lokalnych; prototyp M5 z dodawaniem wyników, podglądem historii, edycją i archiwizacją. Szczegóły materiałów źródłowych pozostają w ich folderach. |
| Wspólne UI | Spójny, wyrazisty róż z zielenią i bursztynem nawyków; jasny i ciemny motyw; kwadratowe kafelki ikon; dopracowana maskotka z animacją i samym cieniem; kopie prototypów do udostępniania. |
| M6 | Samodzielny Android Kotlin/Compose/Room, aparat i galeria, ML Kit Paper, analiza lokalna, ręczne wyniki, zestaw pilotażowy z oddzielną kalibracją i walidacją; demonstracja HTML. Przeniesienie lokalnych przepływów z prototypu, ponowne dopasowanie celów i rzeczywiste powiadomienia. |
| M7 | Rozszerzenie regresji reguł i Room, test północy i stref, dwa API, UI offline, testy reguł i konfiguracja rzeczywistego Firebase. Naprawa utraty draftów, daty zapisu i małego widoku. Rejestr blokerów, macierz wymagań i wewnętrzne APK RC. |
| M8 | Ta dokumentacja, UML, instrukcja od zera, studia przypadków, prezentacja i plan demonstracji. Bez wpisywania nazwisk i bez deklaracji niewykonanej próby przez inną osobę. |

## Architektura istniejąca

Interfejs Jetpack Compose obserwuje PenguinViewModel. ViewModel waliduje akcje i uruchamia operacje asynchroniczne; reguły HabitRules i OcrPolicy nie zależą od ekranu. DAO/Room zapisuje dane SQLite. LocalSettings przechowuje preferencje, SavedStateHandle zachowuje draft ankiety i stan zdjęcia. WorkManager uruchamia przypomnienia. OcrAnalyzer wywołuje model ML Kit dołączony do APK; PhotoFiles ogranicza rozmiar i obsługuje pliki tymczasowe.

Są to warstwy widok → ViewModel → DAO/usługi lokalne, z wydzieloną domeną. Nie ma obecnie osobnego repozytorium sieciowego ani modułu synchronizacji. PendingOperation jest trwałym outboxem, ale bez konsumenta wysyłającego operacje. Z tego powodu reconnect nie zmienia WAITING_FOR_BACKEND na potwierdzone.

Projekt Firebase `pingwinek-c547c`: baza Firestore w Warszawie, anonimowy Auth i zarejestrowana aplikacja. Reguły zezwalają na własne dane oraz odczyt danych grupy jej członkom; wszystkie zapisy klientów są zabronione. Publikacja poprawnie przefiltrowanych danych oraz weryfikacja punktów muszą odbywać się w zaufanej usłudze, której jeszcze nie ma. Rejestracja projektu nie oznacza, że APK się z nim łączy.

## Decyzje architektoniczne (ADR)

| Decyzja | Uzasadnienie | Skutek / ograniczenie |
|---|---|---|
| ADR01: Kotlin, Compose, minimum26 | Natywny aparat, powiadomienia i testy; Android Studio. | Prototyp HTML pozostaje demonstracją, nie silnikiem APK. |
| ADR02: Room + transakcyjny outbox | Jedna transakcja wyniku, operacji i metadanych zdjęcia; unikalny habitId/date. | Offline bez utraty wpisu; wysyłka jest osobną, nieukończoną funkcją. |
| ADR03: dołączony ML Kit | Pierwsza analiza bez pobierania modelu i bez wysyłania zdjęć. | Większy APK; OCR nie potwierdza czytania, daty ani autentyczności. |
| ADR04: ręczny wynik z jawnym statusem | Niepewny model nie powinien blokować prowadzenia nawyku. | Punkty z deklarowanej liczby stron, bez oznaczania jako zweryfikowane czytanie. |
| ADR05: cel od następnego poniedziałku | Zmiana planu nie przelicza zapisanych wcześniej punktów. | Potrzebny test czasu i stref; grupa ma mieć własną strefę, obecnie używana jest strefa urządzenia. |
| ADR06: klient bez prawa bezpośredniego zapisu do chmury | Ochrona punktów, zdrowia i członkostwa przed fałszowaniem. | Wymagany zaufany backend przed uruchomieniem grup. |
| ADR07: WorkManager zamiast dokładnego alarmu | Trwałe zadanie odtwarzane przez system; brak specjalnego uprawnienia exact alarm. | Wybrana godzina jest docelowa; Doze/ograniczenia producenta mogą opóźniać powiadomienia. |

## Model danych i reguły

- HabitRow: id, nazwa, typ, cel, dni, archived, nextGoal/nextDays/effectiveDate. Archiwizacja nie usuwa wyniku.
- EntryRow: id, habitId, date, amount, points, źródło, verificationStatus, syncStatus, snapshot nazwy i jednostki. Unikalność habitId/date. FK RESTRICT do nawyku.
- PendingOperation: id, entryId unikalne, status WAITING_FOR_BACKEND. Brak implementacji retry i potwierdzania.
- PhotoEvidenceRow: entryId jako PK/FK, decyzja, metadane JSON (propozycje i liczba znaków OCR), czas analizy, model i wersja polityki. Bez oryginalnego zdjęcia; FK CASCADE.
- Room v2 dodaje photo_evidence w migracji1→2, nie czyści danych. Eksport schematu wyłączony — warto go dodać w kolejnym etapie.

Maksimum 10 pkt za nawyk, poniżej celu proporcjonalnie, HALF_UP do jednego miejsca, ponad cel nadal10. Sen poniżej5 godzin daje0; cel snu minimum6. Dokładnie75% tygodniowo kwalifikuje. Funkcja zdrowienia: poniżej75% u dowolnej wymaganej osoby −1; dokładnie75% bez pogorszenia0; wszyscy ponad75% +1; wszyscy co najmniej90% +1.5; wspólny odpoczynek +1. Test funkcji nie jest implementacją trwałego rozliczenia grupy.

## UI, UX i sprzęt

Główna nawigacja: Nawyki, Historia, Grupa, Ustawienia. Główna akcja dodania wyniku przy konkretnym nawyku; edycja i archiwizacja osobno. Archiwizacja wymaga potwierdzenia; wyniki mają obecnie tylko podgląd. Motywacja jest pytaniem o pomoc w powrocie do nawyku i może być zmieniana. Ponowne dopasowanie nie kasuje danych, cele istniejących nawyków obowiązują od poniedziałku.

Zdjęcie: liczba stron → aparat/galeria → analiza → decyzja użytkownika o zapisie. Krótki komunikat, wybór propozycji i pełny tekst na żądanie; w historii pozostają wyłącznie skrócone metadane. Anulowanie aparatu nie usuwa wpisanej liczby. Brak aplikacji aparatu prowadzi do komunikatu z alternatywą galerii. Nie ma automatycznego licznika kroków ani odczytu snu z urządzenia.

Powiadomienia wymagają zgody na Android13+, można ustawić godzinę i wysłać próbny komunikat „Chwila na Twoje nawyki”. Worker powiadamia wyłącznie wtedy, gdy pozostał zaplanowany nawyk bez wpisu. Testowy przycisk wysyła niezależnie od planu, jako sprawdzenie uprawnień. Testy API26/35 to emulatory, nie fizyczny telefon.

## ML, OCR i prywatność

Aktualny przepływ zdjęć używa ML Kit Text Recognition16.0.1, model alfabetu łacińskiego dołączony do APK. OcrAnalyzer koryguje orientację EXIF, ogranicza rozmiar bitmapy i uruchamia rozpoznawanie lokalnie, także offline. OcrPolicy interpretuje podpisy oraz jednostki polskie/angielskie, nie rozpoznaje marki aplikacji.

Czytanie wymaga dostatecznie czytelnego fragmentu tekstu; nie jest dowodem przeczytania ani liczby stron. Sen i kroki otrzymują listę możliwych wartości. Użytkownik wybiera liczbę i potwierdza dzień. Cele, podpisane fazy snu, zegar, dystans i część dat są pomijane. Nie ma gwarancji zgodności ze wszystkimi układami i językami. Przy niejasności dostępny jest tekst na żądanie oraz ręczny zapis.

Statusy: OCR_TEXT_DETECTED dla tekstu i zadeklarowanych stron; OCR_USER_CONFIRMED dla potwierdzonego wyniku liczbowego. Zmiana liczby na inną niż propozycja wymaga zapisu ręcznego. Pełny tekst nie jest utrwalany; lokalne metadane zapisują liczbę znaków, propozycje, model, czas i sposób zatwierdzenia. Schemat Room pozostaje v2. Oryginał galerii zostaje; kopia robocza usuwana jest w finally.

Historyczny pilotaż M6 badał Paper na12 obrazach, nie jakość obecnego OCR. Wynik1/3 pozytywnych zdjęć walidacji zaakceptowany i0/3 fałszywych akceptacji należy wyłącznie do tamtej polityki. Aktualne testy OCR na syntetycznych zdjęciach oraz regresja są w milestone7/ocr/. Nie zastępują prób własnych, prawdziwych podsumowań z różnych aplikacji.

Dokładny przebieg, formaty i ograniczenia: ../milestone7/OCR — instrukcja i ograniczenia.md.

## Testy i ograniczenia odbioru

Aktualizacja OCR ma osobny raport: milestone7/ocr/Raport OCR.md. Poprzednie liczniki i raport M7 pozostają historycznymi wynikami RC1.

M7 zawiera wyniki JUnit, instrumentacji obu API, lokalnych reguł Firestore, rzeczywistej próby dostępu oraz UI. Szczegółowe liczniki i statusy po wykonaniu: `../milestone7/Raport testów M7.md`, `../milestone7/evidence/`.

Blokery: brak kont i grup w APK, brak synchronizacji/outbox consumer i rozstrzygania konfliktów, brak trwałego serwerowego zdrowia, czwartego nawyku, progresji i przedłużenia; historia nie pokazuje brakujących dni. Testy reguł nie zastępują pełnego E2E. Nie wykonano testu na fizycznym telefonie, oceny przez niezależną osobę, próby zespołowej obrony ani uzgodnienia z prowadzącym. Nie można deklarować pełnego odbioru M7/M8.
