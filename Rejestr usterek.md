# Rejestr usterek M7

| ID / priorytet | Odtworzenie i skutek | Zmiana / ponowny test | Stan |
|---|---|---|---|
| B01 / P1 | Aplikacja otwarta przed północą; zapis tuż po północy mógł użyć poprzedniego dnia i celu. | Wstrzyknięty Clock, odświeżanie daty przed akcją i analiza zdjęcia, stała data transakcji; test niedziela→poniedziałek. | Naprawione, test Android. |
| B02 / P1 | Ankieta → Wstecz → Dalej resetowała odpowiedzi. | Draft w SavedStateHandle; UI02 na API26/35. | Naprawione. |
| B03 / P1 | Cofnięcie z ankiety gubiło wybór motywacji i blokowało Dalej. | Zachowanie draftu motywacji; UI02 i test stanu. | Naprawione. |
| B04 / P2 | Ekran startowy 320 dp: główna akcja poza pierwszym widokiem. | Mniejsza maskotka i nagłówek na małym ekranie; UI01, welcome.png. | Naprawione. |
| B05 / P2 | Duży tekst: nagłówek i filtry miały za mało szerokości. | Schowanie pomocniczej etykiety, FlowRow filtrów i typów nawyków. | Zmiana wdrożona; dowody w testach UI17. |
| T01 / test | Fixture zakładał pusty katalog po innych testach; błędnie wymagał przyszłego celu także od nowo dodanych typów. | Oddzielono stare ID i nowe nawyki, sprawdzono zachowanie wpisów. | 15/15 testów na każdym API. |
| T02 / środowisko | Android8: shell svc wifi bez CHANGE_WIFI_STATE kończył się 137. | Przełącznik systemowy Settings i dumpsys connectivity; nie jest to awaria aplikacji. | Obejście testowe. |
| T03 / test | Font1.8: przewijanie zaczynało się na dolnej nawigacji; angielska zgoda miała apostrof typograficzny. | Przewijanie w rzeczywistych bounds przewijalnej treści, obie pisownie Don't allow. | Poprawiona automatyzacja. |
| O01 / P0 | Próba utworzenia pary i synchronizacji: brak klienta Firebase i zaufanego backendu. | Wymaga Auth/SDK, komend z idempotencją, walidacji serwerowej, projekcji publicznej i testu E2E dwóch urządzeń. Same reguły zabraniają klientom zapisu. | **Otwarte, blokuje odbiór pełnego MVP.** |
| O02 / P1 | Upływ 14 dni i automatyczne zwiększanie celów niczego nie uruchamiają. | Wymagany automat i testy czasu; zakres ustalony w M1. | Otwarte. |
| O03 / P1 | Historia nie pokazuje dni bez wpisu; brak dodatkowego dnia za streak. | Wymaga osi planowanych dni i spójnego rozliczenia serwerowego. | Otwarte. |
| O04 / P1 | Zdjęcie papieru nie dowodzi czytania; model odrzuca lub nie rozstrzyga część poprawnych zdjęć. | Ręczny zapis z oznaczeniem; raport pilotażowy i próby własnych zdjęć przed odbiorem. | Jawne ograniczenie zaakceptowanego zakresu M6. |

P0 = blokada podstawowego scenariusza MVP, P1 = istotna brakująca funkcja lub ryzyko danych, P2 = czytelność/wygoda.
