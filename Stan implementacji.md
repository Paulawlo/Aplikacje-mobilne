# Milestone 6 — stan implementacji

Stan: 5 grudnia 2026. Wymagania źródłowe pozostają w `milestone6.typ` i `milestone6.pdf`.

## Zrealizowane

- Android 0.2.0: spójny motyw jasny i nocny, DM Sans, kwadratowe ikony, animowany SVG pingwinka (oddech, mruganie i machanie; bez podstawki). Ekrany pozostają natywne w Compose.
- Pierwszy start: wybór sposobu motywowania, ankieta, edytowalne propozycje czytania, snu i kroków. Istniejąca baza otwiera ekran główny bez powtarzania onboardingu. „Dopasuj cele ponownie” zachowuje identyfikatory, historię, punkty i kolejkę; plan zapisuje się w jednej transakcji.
- Ustawienia motywacji i wyglądu są trwałe. Niezatwierdzony wybór motywacji można anulować. Formularz wyniku zachowuje wpisaną liczbę po zmianie motywu oraz anulowaniu aparatu.
- Archiwizacja z potwierdzeniem, podgląd zapisanego wyniku bez edycji, filtry historii wszystkich/dzisiejszych/zarchiwizowanych wyników i rzeczywisty pasek tygodnia.
- Rzeczywiste przypomnienia lokalne WorkManager 2.9.1: godzina, kanał powiadomień, zgoda Android 13+, próbne powiadomienie, kolejne uruchomienie następnego dnia, przeliczenie terminu po zmianie zegara lub strefy. Powiadomienie jest pomijane, gdy wszystkie zaplanowane na dziś nawyki mają wpis. Praca w tle podlega ograniczeniom oszczędzania energii systemu.
- Model i zapis ML pozostają zgodne z opisem poniżej. Firebase sprawdzono w folderze: konfiguracja M2 służy wyłącznie emulatorowi. Brak rzeczywistego projektu potwierdziła użytkowniczka; grupy i wysyłanie danych pozostają niedostępne.

- Samodzielny projekt Kotlin/Compose/Room, z poprzednią logiką punktów i harmonogramów. M5 nie zawierał pliku domeny `Habit.kt`; do M6 dołączono go z M4.
- Prawdziwy model `com.google.mlkit:image-labeling:17.0.9`, w wariancie **bundled**, zgodny z minSdk 26. Wybrana wersja i etykieta zostały sprawdzone w dokumentacji producenta. Nie dodano Firebase ani klucza API.
- Zakres zaakceptowany po sprawdzeniu etykiet: analiza **Paper** w czytaniu. Wykrywanie papieru nie potwierdza książki, wykonania nawyku ani liczby stron. Sen i kroki są ręczne.
- Aparat systemowy `TakePicture` z `FileProvider` i wybór obrazu przez `OpenDocument`. Oryginał z galerii nie jest modyfikowany; do analizy używana jest ograniczona rozmiarem kopia.
- Odczyt i analiza poza wątkiem UI, ograniczenie wymiarów do 1600 px przez próbkowanie, orientacja EXIF wraz z odbiciami. Listy etykiet zachowują tekst, indeks i pewność.
- Pozytywny, negatywny, niepewny wynik i błąd; ponowienie aparatem lub galerią. Przy niepewności są wskazówki kadrowania. W każdym przypadku można świadomie wybrać ręczny zapis bez weryfikacji zdjęciem i otrzymać punkty zgodnie z deklaracją.
- Zamykanie klienta modelu i zwalnianie bitmapy dopiero po zakończeniu zadania ML. Usuwanie pliku po analizie, błędzie i anulowaniu; sprzątanie osieroconych plików po kolejnym uruchomieniu. Stan oczekującego aparatu jest przechowywany przez `SavedStateHandle`; przywrócona przerwana analiza nie odzyskuje pozytywnego wyniku.
- Jeden wpis dziennie na nawyk: blokada UI podczas pracy oraz unikalny indeks `(habitId, date)` w Room. Wpis, metadane analizy i kolejka zapisywane atomowo.
- Baza v2: nowa tabela `photo_evidence`, niedestrukcyjna migracja v1→v2. Historia i wcześniejsze statusy nie są zamieniane na zweryfikowane.
- Próba modelu: 12 niezależnych publicznych obrazów, dwie oddzielne części po 6, próg wybrany wyłącznie z części kalibracyjnej, surowe etykiety, czasy i źródła w `testy-ml`.
- Demonstracja HTML M6 zachowuje aktualny styl, dzień/noc, kwadratowe ikony i animowanego pingwinka z samym cieniem. Wyraźnie odróżnia symulację od prawdziwego modelu.

## Znaczenie statusów

| Status wpisu | Co oznacza |
|---|---|
| `OBJECT_DETECTED` | Wykryto papier; liczba stron jest deklaracją użytkownika. |
| `MANUAL_UNVERIFIED` | Ręczny wynik czytania, bez weryfikacji zdjęciem. |
| `MANUAL` | Ręczne kroki lub sen. |
| wcześniejszy `UNVERIFIED` | Niezmieniony testowy wpis z M5; migracja go nie potwierdza. |

Wszystkie nowe wpisy mają `LOCAL_ONLY`, a ich operacje `WAITING_FOR_BACKEND`. Brak internetu nie uniemożliwia analizy ani lokalnego zapisu. Powrót sieci nie oznacza jeszcze wysłania danych.

## Sprawdzone

Gotowy APK, testy reguł i progu, kontrole lint, testy modelu offline na API 26, galerii, awarii zadania modelu, ponownego zapisu, kolejki, transakcji, migracji i odzyskania po przerwaniu. Dokładne wyniki i artefakty: `testy-ml/Raport.md`.

## Ograniczenia i następne próby

Jest to pilotaż, nie walidacja jakości produkcyjnej. Część pozytywna próby sprawdzającej zawiera tylko trzy obrazy; dwa nie uzyskały akceptacji. Rozpoznawanie musi pozostać opcjonalne. Nie ma detekcji oszustw, rozpoznawania e-booków ani OCR; zdjęcie kartki, plakatu lub ekranu może zostać błędnie zinterpretowane.

Własne zdjęcia z różnych telefonów, tła i oświetlenia trzeba dodać zgodnie z przygotowaną instrukcją. Testy na fizycznych urządzeniach, wymuszone ubicie procesu w systemowym aparacie różnych producentów i długotrwałe próby nie zostały wykonane. Prawdziwa synchronizacja wymaga kolejnego etapu: backendu, autoryzacji i przetwarzania idempotentnego; nie udajemy jej w tej wersji.

Przetwarzanie obrazów ML Kit jest lokalne, ale SDK może przesyłać metryki działania. Nie utożsamiamy tego z całkowitym brakiem jakiegokolwiek ruchu SDK. Zobacz [warunki i prywatność ML Kit](https://developers.google.com/ml-kit/terms).

## Dokumentacja producenta

- [Integracja Android i wariant dołączony](https://developers.google.com/ml-kit/vision/image-labeling/android)
- [Lista etykiet: Paper, indeks 273; brak Book](https://developers.google.com/ml-kit/vision/image-labeling/label-map)
- [Warunki ML Kit i modeli](https://developers.google.com/ml-kit/terms) — model nie jest objęty licencją Apache samym faktem udostępnienia przykładu kodu na tej licencji.
