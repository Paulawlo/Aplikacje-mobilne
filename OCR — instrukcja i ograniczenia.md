# OCR — analiza zdjęć w Pingwinku

Wersja 0.4.0-ocr, Android API26+, ML Kit Text Recognition16.0.1 z modelem alfabetu łacińskiego dołączonym do APK. Pierwszy odczyt nie wymaga internetu. Funkcje grup i synchronizacji pozostają niezaimplementowane; OCR ich nie zastępuje.

## Jak używać

1. Dodaj lub otwórz aktywny nawyk i wybierz dodanie wyniku.
2. Czytanie: najpierw podaj liczbę stron. Sen i kroki: możesz zacząć od pustego pola i odczytać podsumowanie.
3. Wybierz Aparat lub Galeria. Przytnij obraz do czytelnego podsumowania/tekstu, zostaw podpis i jednostkę wyniku.
4. Przy czytaniu zobaczysz, czy odczytano dostatecznie dużo tekstu. Liczba stron nadal jest Twoją deklaracją; OCR nie potwierdza czytania.
5. Przy śnie i krokach wybierz właściwą propozycję, gdy pojawi się ich kilka. Potwierdź, że podsumowanie dotyczy dzisiaj, i zapisz wynik z OCR. Ten krok potwierdza użytkownik, nie model.
6. Pełny tekst otworzysz przyciskiem Pokaż rozpoznany tekst i zamkniesz przyciskiem Ukryj. Jeżeli parser nie znajdzie wyniku, tekst pozostaje do podglądu; możesz wpisać wynik ręcznie.
7. Sen można wpisać jako7:30 lub7,5. OCR z dokładnością do minuty wstawia zapis godz:min, bez utraty minut. Punkty nadal wynikają z dotychczasowych reguł.

## Co rozpoznajemy

Podpisy polskie i angielskie, m.in. kroki/kroków/steps oraz sen/czas snu/total sleep. Liczby kroków mogą mieć separator spacji, przecinka lub kropki; obsługiwane są też jednostki k/tys. Czas snu:7h30m,7 godz.30 min,450 min,7.5 hours oraz pojedynczy czas07:30 przy wyraźnym podpisie czasu całkowitego.

Parser pomija cele, średnie, dystans, kalorie, daty w obsługiwanych formatach, zegar paska statusu oraz podpisane fazy REM/deep/light. Nie ma pewnej obsługi każdego układu wszystkich aplikacji ani wszystkich języków. Inaczej ułożone bloki, brak jednostki, wykresy, słaba jakość i błędy OCR mogą uniemożliwić propozycję lub dać złą liczbę. Wybór użytkownika i ręczny zapis są obowiązkową częścią zabezpieczenia przed pomyłką.

Gdy jest kilka propozycji, aplikacja nie wybiera za Ciebie. Zmiana liczby na wartość nieobecną w odczycie blokuje zapis jako OCR; taką wartość można nadal zapisać ręcznie. Bez aktualnego zdjęcia i potwierdzenia dnia nie można nadać statusu OCR wynikom snu/kroków. Data ani autentyczność zrzutu nie są automatycznie weryfikowane.

## Historia i prywatność

Czytanie: OCR_TEXT_DETECTED — wykryto tekst, liczba stron zadeklarowana. Sen/kroki: OCR_USER_CONFIRMED — wynik odczytany i potwierdzony przez użytkownika. Ręczne wyniki zachowują własne statusy. Wpis jest lokalny; nie jest to potwierdzenie serwera.

Model działa na urządzeniu. Robocza kopia zdjęcia jest usuwana po analizie; oryginał galerii pozostaje. Pełny odczytany tekst jest dostępny tylko w bieżącym podglądzie, nie trafia do historii ani synchronizacji. W istniejącej tabeli photo_evidence zapisujemy decyzję, model, czas, liczbę znaków, propozycje liczb i sposób zatwierdzenia; bez pełnego tekstu. Schemat Room pozostaje v2, nie ma migracji ani czyszczenia danych.

Stary PaperAnalyzer pozostaje w kodzie dla regresji historycznego M6; aktualny ekran dodawania wyniku używa OcrAnalyzer. Historyczny pilotaż Paper nie jest oceną jakości OCR. Testy OCR mają oddzielny raport i syntetyczne obrazy bez danych osobowych. Własne zrzuty Samsung Health, Google Fit, Mi Fitness, Garmin i innych aplikacji wymagają osobnej walidacji przed obietnicą zgodności z każdym formatem.

Dokumentacja SDK: https://developers.google.com/ml-kit/vision/text-recognition/v2/android
