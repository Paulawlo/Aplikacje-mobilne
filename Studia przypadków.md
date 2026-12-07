# Studia przypadków

Przyjęto formę: kontekst → działanie → oczekiwanie → dowód → ograniczenie. Prowadzący nie podał innej interpretacji; zgodność tego formatu wymaga potwierdzenia.

## 1. Powrót do planowania bez utraty historii

Osoba ma zapisany wynik i chce zmienić cele. W Ustawieniach wybiera Dopasuj cele ponownie, w ankiecie zmienia sen, cofa się do sposobu motywacji i wraca. Odpowiedzi mają pozostać. Zatwierdzenie istniejących nawyków ustawia zmianę od następnego poniedziałku, bez zmiany dawnych punktów. M7 naprawia utratę draftów; UI02–03, NativeParityTest i Milestone7RulesTest sprawdzają to zachowanie. Nowo dodany, wcześniej nieobecny typ otrzymuje początkowy plan od razu; test odróżnia go od aktualizacji istniejącego.

## 2. Odczyt zdjęcia i decyzja użytkownika

Osoba podaje4 strony przy celu5 i dodaje zdjęcie tekstu. OCR wykrywa fragment, lecz nie potwierdza przeczytania; zapis daje8 pkt i status OCR_TEXT_DETECTED. Przy śnie7h30m propozycja wstawia7:30, a przy krokach8432 wybierana jest właściwa liczba spośród możliwych. Użytkownik musi potwierdzić, że podsumowanie dotyczy dzisiaj. Brak potwierdzenia lub zmiana na inną liczbę blokują status OCR, lecz pozostaje ręczny zapis. Pełny tekst można pokazać na żądanie; nie jest utrwalany w historii. Testy modelu, parsera i ViewModel opisuje raport OCR w M7/ocr. Testy syntetyczne nie dowodzą zgodności ze wszystkimi aplikacjami.

## 3. Brak internetu i restart

Wyłączona sieć w oddzielnym emulatorze, lokalny model, wpis czytania i snu, force-stop i ponowne otwarcie. Wyniki i kolejka pozostają. Po przywróceniu sieci wpisy nadal są WAITING_FOR_BACKEND: aplikacja uczciwie nie udaje wysyłki. UI09 i UI14 oraz Room reopen potwierdzają trwałość; brak faktycznej synchronizacji jest otwartym blokerem. Nie można z tego przypadku wnioskować o rozwiązywaniu konfliktów serwera.

## 4. Prywatność w prawdziwym Firestore

Trzy jednorazowe konta: dwa członków, jedno obce. Administrator tworzy wyłącznie dane próbne; odczyty i próby fałszywego zapisu wykonują tokeny klientów. Członek czyta projekcję grupy, partner nie czyta prywatnego wyniku, obcy nie czyta grupy, równoczesne fałszywe zapisy są blokowane, odebranie członkostwa odcina starą sesję. Dowód: M7/evidence/cloud-rules-trial.json,8 scenariuszy. Konta i fixtures usunięto w finally. Nie jest to dowód działającej pary w aplikacji Android.

## 5. Zapis przy zmianie dnia

Wstrzyknięty zegar: niedziela23:59:59 → poniedziałek00:00 w Europe/Warsaw. Zmiana celu5→10 ma wejść od poniedziałku; zapis4 stron ma przypisać poniedziałek i4 pkt. Regresja Milestone7RegressionTest sprawdza odświeżenie daty przed akcją, bez czekania na30-sekundowy ticker. Osobny test porównuje UTC i Warszawę. Brak uzgodnionej serwerowej strefy grupy pozostaje granicą lokalnej implementacji.
