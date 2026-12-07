# OCR — raport wdrożenia i prób

Wersja0.4.0-ocr, versionCode4, pakiet pl.edu.pwr.penguin. Dodano rzeczywisty ML Kit Text Recognition16.0.1 z dołączonym modelem łacińskim. Ekran wyników wszystkich trzech rodzajów nawyków używa OcrAnalyzer, nie klasyfikatora Paper. Zdjęcia z aparatu i galerii przechodzą przez ten sam pipeline.

## Wyniki

| Sprawdzenie | Wynik |
|---|---|
| JUnit |26/26, w tym9 testów OcrPolicy oraz istniejąca regresja. |
| Android API26 |21/21, rzeczywisty OCR i regresja wykonane przy potwierdzonym braku aktywnej sieci. |
| Android API35 |21/21, ten sam zestaw offline. |
| UI przez rzeczywistą galerię API35 |9/9 punktów kontrolnych: onboarding, wiele propozycji, tekst na żądanie, potwierdzony zapis kroków, sen7:30, ręczny zapis, tekst strony, status czytania i restart historii. |
| Build i lint |Sukces,0 błędów lint,15 wcześniejszych ostrzeżeń zależności/KAPT/locale/ekstrakcji danych. |
| Aktualizacja emulatora użytkowniczki |Wszystkie wiersze Room zachowane; szczegóły evidence/upgrade-preserved.json. Nie czyszczono danych. |
| Dokumentacja M8 |PDF,10 slajdów,4 UML; obrazy i nawigacja sprawdzone w Chrome, brak błędów JS i poziomego przepełnienia na390px. |

Instrumentacja obejmuje5 testów samego OCR (tekst, kroki, sen, pusty/uszkodzony obraz, EXIF i zachowanie oryginału),3 testy PhotoFlow (galeria, przerwanie analizy, potwierdzenie dnia/liczby) i13 wcześniejszych testów. Testy parsera obejmują polskie/angielskie podpisy, separatory, kilka liczb, cele, daty, zegary, dystans, fazy snu, błędne minuty i format godz:min.

Pierwszy przebieg API35 nie miał zgody POST_NOTIFICATIONS dla nowego pakietu testowego; zawiódł istniejący test powiadomień, a OCR przeszedł. Po nadaniu uprawnienia testowego pełne21/21 przeszło. UI wymagał poprawki kliknięcia pliku zamiast systemowego przycisku Preview oraz przewinięcia do pola snu; to korekty automatyzacji. Ostatnie kroki UI powtórzono osobno bez resetu poprzednich poprawnych punktów.

## Bezpieczeństwo interpretacji

OCR nie wybiera za użytkownika, nie potwierdza daty/autentyczności ani przeczytania strony. Liczba kroków lub czas snu mogą być zapisane jako OCR tylko wtedy, gdy zgadzają się z propozycją, istnieje aktualna analiza dla tego nawyku/dnia i użytkownik potwierdzi dzień. Inna liczba wymaga ręcznego zapisu. Czytanie ma zadeklarowaną liczbę stron i status OCR_TEXT_DETECTED; sen/kroki mają OCR_USER_CONFIRMED. Punkty, harmonogramy i unikalny wpis dzienny zachowano.

Pełny rozpoznany tekst i robocze zdjęcie nie są utrwalane w historii. W istniejącej tabeli photo_evidence pozostaje skrócony audyt: liczba znaków, propozycje, model, czas, decyzja i sposób potwierdzenia. Schemat Room nadalv2. Surowe teksty w dołączonych testowych logach pochodzą wyłącznie z syntetycznych obrazów bez prywatnych danych.

## Granice oceny

Próby OCR używają syntetycznych obrazów z czytelnym tekstem. Potwierdzają działanie modelu i integracji, nie skuteczność na wszystkich prawdziwych zrzutach i zdjęciach. Różne układy Samsung Health, Google Fit, Mi Fitness, Garmin i innych aplikacji wymagają osobnego korpusu oraz oceny. Nie przeprowadzono pomiaru czułości/specyficzności OCR na takim korpusie ani nowej próby aparatu fizycznego telefonu. Historyczny wynik Paper1/3 z M6 nie jest wynikiem OCR.

Nie dodawano grup ani synchronizacji. Te blokery pełnego MVP nadal obowiązują. Poprzedni raport M7 i jego APK0.3.0-rc1 pozostają historyczne; źródła RC1 zachowano w archive/Pingwinek-M7-RC1-source.zip.

## Odtworzenie

JDK17 i SDK35: gradlew.bat testDebugUnitTest lintDebug assembleDebug. Do testów urządzeniowych: gradlew.bat -PpenguinApplicationId=pl.edu.pwr.penguin.ocrtest assembleDebug assembleDebugAndroidTest. Używaj odrębnych emulatorów i pakietu ocrtest; testy mogą usuwać jego dane. Nigdy nie uruchamiaj testów na instalacji z własną historią.

Skrypt tools/run_android_tests.py wymaga ANDROID_HOME i dwóch emulatorów testowych o numerach5582(API26) i5584(API35). Skrypt tools/ocr_ui.py używa tylko5584 i ocrtest, wymaga Pillow i czcionki Arial systemu Windows. Tworzy wyłącznie syntetyczne podsumowania i czyści wyłącznie pakiet testowy. Dokumentacja korzystania z funkcji: ../OCR — instrukcja i ograniczenia.md.
