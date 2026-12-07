# Demonstracja i przygotowanie obrony

Aktualizacja0.4: pokaż także podsumowanie kroków lub snu, wybór liczby, potwierdzenie dnia i rozwijany tekst. Stare nagranie lokalne przedstawia RC1; nowe zrzuty OCR są w M7/ocr/ui/.

## Przebieg 5–7 minut

1. Problem i zakres: osoba budująca trzy nawyki, lokalne funkcje działają, grupa pozostaje do wdrożenia. Nie przedstawiaj animowanej maskotki jako potwierdzonego wspólnego stanu.
2. Czysta aplikacja testowa: sposób motywacji, ankieta, trzy cele. Cofnij i wróć, aby pokazać zachowanie odpowiedzi.
3. Czytanie: wpisz4 strony, otwórz aparat, anuluj, pokaż zachowaną liczbę. Wybierz czytelną stronę z tekstem z galerii. Przy niepewności pokaż wskazówki i ręczny zapis. Nie obiecuj konkretnego wyniku na losowym zdjęciu.
4. Historia:8 punktów i jawny status ręczny. Archiwizacja z potwierdzeniem zachowuje wpis. Tryb dzień/noc.
5. Offline: na urządzeniu testowym wyłącz sieć, otwórz ponownie. Wpisy pozostają; po włączeniu sieci nie ogłaszaj synchronizacji — kolejka nadal oczekuje.
6. Ustawienia: godzina przypomnienia, zgoda, próbne „Chwila na Twoje nawyki”. Wyjaśnij opóźnienia WorkManager.
7. Raport M7: wyniki testów i realne reguły Firestore. Zakończ planem brakującego backendu oraz ograniczeniami pilotażu ML.

## Dwa urządzenia — warunek niewykonany

API26 i35 posłużyły do testów zgodności, nie do parowania. Pełne wymagane demo: dwa konta → zaproszenie → para → niezależne wyniki → wspólny stan → offline → reconnect, wymaga ukończenia O01. Nie zastępuj tego dwoma niezależnymi listami ani przełącznikiem scenariuszy HTML. Po wdrożeniu powtórz test obcego konta i równoczesnych wpisów w rzeczywistej usłudze.

## Plan awaryjny

Zrzuty z wykonanych testów w demo/ oraz M7/evidence/api*/. Lokalne nagranie, jeśli obecne w demo/, pokazuje tylko działający zakres lokalny. Przy niedostępnym aparacie pokaż galerię lub ręczny wpis. Przy niedostępnej sieci ML bundled i Room nadal działają. Przy błędzie emulatora użyj nagrania i raportu; nie deklaruj wtedy sprawdzenia na żywo.

## Pytania, na które trzeba umieć odpowiedzieć

- Dlaczego OCR nie dowodzi czytania i dlaczego nie liczymy stron ze zdjęcia?
- Jak oddzielamy błędy OCR od błędów parsera? Dlaczego syntetyczne próby nie wystarczają do oceny wszystkich aplikacji? Historyczne1/3 dotyczy Paper, nie OCR.
- Jak indeks i transakcja Room zapobiegają podwójnemu wpisowi?
- Co stanie się o północy, przy zmianie strefy i przy zmianie celu?
- Dlaczego outbox bez konsumenta nie oznacza synchronizacji?
- Które dane są prywatne, a które ma otrzymać grupa? Kto publikuje projekcję?
- Dlaczego klient nie może sam zmieniać zdrowia ani punktów w chmurze?
- Dlaczego wybrana godzina powiadomienia może być opóźniona?
- Które funkcje są tylko planowane i co blokuje odbiór MVP?

## Lista przed oddaniem

- [ ] Prowadzący potwierdził termin, format plików i interpretację case studies (na razie nie podał).
- [ ] Inna osoba wykonała instrukcję od zera i wpisała wynik.
- [ ] Osoby prezentujące rozumieją własny kod i ograniczenia; próba czasowa wykonana.
- [ ] Domknięto natywne konta/grupy/backend, a pełny scenariusz dwóch urządzeń przeszedł.
- [ ] Wykonano próbę na fizycznym telefonie i własnych zdjęciach.
- [ ] Sprawdzono ostateczny pakiet, sumy SHA256, brak sekretów i niedziałających odnośników.

Przegląd kodu przez AI wykonano w M7 w zakresie daty, zapisu Room, draftów, UI, reguł i ML; znalezione poprawki mają testy. Nie zastępuje to zrozumienia i przeglądu przez zespół. Nie przypisano prac do osób na życzenie użytkowniczki.
