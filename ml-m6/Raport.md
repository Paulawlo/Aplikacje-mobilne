# Milestone 6 — raport prób

Aktualizacja interfejsu 0.2.0: bieżący APK, testy i zachowanie danych opisano w [raporcie UI](../testy-ui/Raport.md). Poniższe pomiary czasu i skrót APK pochodzą z pierwotnej próby ML; nie są pomiarami wydajności nowego interfejsu.

Data: 5 grudnia 2026. Środowisko: osobny emulator Android API 26, Android SDK built for x86_64, x86_64. Model dołączony do APK; Wi‑Fi i transmisja danych wyłączone przed pierwszą próbą. To pomiary na emulatorze, nie obietnica czasu na telefonie.

## Model, zakres i próg

`com.google.mlkit:image-labeling:17.0.9` (bundled), minSdk aplikacji 26. [Dokumentacja producenta](https://developers.google.com/ml-kit/vision/image-labeling/android) podaje minimum API 23 i około 5,7 MB przyrostu rozmiaru dla wariantu dołączonego. Gotowy testowy APK ma **54.2 MiB**; obejmuje kod Compose/Room i biblioteki natywne dla różnych architektur. W APK znajduje się model `assets/mlkit_label_default_model/mobile_ica_8bit_with_metadata_tflite` o rozmiarze **3,042,638 bajtów**.

Używamy etykiety **Paper**, indeks 273 na [oficjalnej liście etykiet](https://developers.google.com/ml-kit/vision/image-labeling/label-map). Nie ma na niej Book. Nie przyjmujemy Paper, Fiction ani Comics za dowód przeczytania książki; do akceptacji detekcji używana jest tylko dokładna etykieta Paper, która rzeczywiście pojawiła się w próbnych obrazach.

Próg akceptacji: **0.75**, wersja polityki `paper-v1-pilot-2026-12-05`. Kandydaci: 0.55, 0.6, 0.65, 0.7, 0.75, 0.8, 0.85, 0.9. Wybór używa wszystkich sześciu próbek kalibracyjnych: maksymalizuje `TP - 5×FP`, a przy remisie wybiera wyższy próg. Dane sprawdzające nie są wejściem tego wyboru. To reguła pilotażowa na małej próbie, nie próg zatwierdzony do produkcji.

Paper od 0,35 do progu oznacza niepewność. Poniżej 0,35, przy pewnej etykiecie innego obiektu (co najmniej 0,70), wynik jest negatywny; w pozostałych przypadkach niepewny. Błąd odczytu lub zadania SDK jest osobnym stanem. Klient SDK zbiera etykiety od 0,10, aby raport mógł pokazać również niższe pewności.

## Zestaw i wyniki

**12 niezależnych obrazów:** 6 do kalibracji (3 pozytywne, 3 negatywne) oraz 6 do sprawdzenia (3 pozytywne, 3 negatywne). Nie użyto przekształconych kopii pomiędzy częściami. Podział i SHA-256 są w `manifest.csv`; etykiety oczekiwane wpisano przed wykonaniem modelu. Pozytywne obrazy obejmują otwartą książkę przy oknie, gazety na różnych tłach i skany drukowanych stron. Rzeczywiste warunki fotografowania publicznych źródeł nie są w pełni znane; nie przypisujemy im pomiarów oświetlenia.

| Część / klasa | Pozytywny | Negatywny | Niepewny | Błąd |
|---|---:|---:|---:|---:|
| Kalibracja / papier | 1 | 1 | 1 | 0 |
| Kalibracja / inne obiekty | 0 | 2 | 1 | 0 |
| Sprawdzenie / papier | 1 | 0 | 2 | 0 |
| Sprawdzenie / inne obiekty | 0 | 3 | 0 | 0 |


W części sprawdzającej: **1/3** pozytywne obrazy zaakceptowane; **0/3** fałszywych akceptacji obrazów negatywnych. Jednoznacznych fałszywych odrzuceń: **0**, ale **2/3** obrazów pozytywnych nie otrzymało akceptacji, bo były niepewne. Przy liczeniu każdej nieakceptacji jako FN daje to 2 FN i czułość 33,3%. Tych liczb nie należy przedstawiać jako wysokiej skuteczności ani zabezpieczenia przed oszustwem.

Wniosek: domyślny model słabo pokrywa ten przypadek użycia. Analiza pozostaje opcjonalna; ręczny zapis daje punkty według zadeklarowanych stron i ma osobny, uczciwy status. Potrzebne są własne próby terenowe zgodnie z `Wlasne zdjecia.md`.

## Czas

Mierzono przygotowanie obrazu, utworzenie klienta i wykonanie modelu. Pierwszy obraz w procesie: **537 ms**. Cały zestaw: średnia **199.1 ms**, mediana **155.5 ms**, zakres **132–537 ms**. Część sprawdzająca: średnia **160.3 ms**. Wyświetlanie aparatu, kopiowanie obrazu z galerii oraz czas decyzji użytkownika nie są częścią tej miary.

## Testy implementacji

- 8 testów JUnit: reguły nawyków, granice progów, inne etykiety, brak etykiet i niepoprawne pewności — bez błędów.
- 9 testów instrumentacyjnych API 26 — bez błędów: model na 12 obrazach offline; jednoczesny zapis; atomowość kolejki; uszkodzony obraz; kontrolowana awaria zadania modelu i zamknięcie klienta; sprzątanie; migracja v1→v2; pełny przepływ galerii, pozytywny i ręczny zapis; odzyskanie po przerwanej analizie.
- 16 scenariuszy HTML: cztery wyniki × dwa tryby × dwie szerokości (320 i 390 px), walidacja, zachowanie liczby stron, pojedynczy zapis, status i brak żądań sieciowych — bez błędów.
- Osobna próba natywnego interfejsu: uruchomienie i anulowanie aparatu systemowego, zachowanie 4 stron, zapis ręczny z 8 pkt i oznaczeniem bez weryfikacji, ponowny odczyt po `force-stop` — potwierdzone. Początkowa konfiguracja emulatora bez nawigacji systemowej wywoływała błąd `com.android.systemui`; poprawiono profil emulatora przed końcową próbą. Aplikacji nie przypisujemy błędu procesu systemowego.
- Strona wyboru: trzy samodzielne prototypy M3/M5/M6 otwierają się, także z wybranym trybem nocnym.
- `assembleDebug`, `assembleDebugAndroidTest`, `testDebugUnitTest`, `lintDebug`: zakończone poprawnie. Lint zgłasza ostrzeżenia dotyczące m.in. nowszych wersji zależności, KAPT i brakującej ikony launchera; brak błędów lint. Nie są to testy jakości modelu.

Surowe logi: `build-output.txt`, `instrumentation-output.txt`, `prototype-output.txt`; raporty XML: `raporty/`. `wyniki.csv` zawiera każdą próbkę z pewnością Paper, najważniejszymi etykietami i czasem; `raw-results.jsonl` przechowuje pełny zwrócony zestaw etykiet.

## Spójność i prywatność

SHA-256 APK z pierwotnej próby ML (0.1.0): `8d61d46fde3692071557d9d33d7977e0616bcdcc81d19bab9a48fc4e5f3088e3`.

Analiza zapisuje metadane bez zdjęcia. Nie nazywamy wyniku zweryfikowanym nawykiem: status `OBJECT_DETECTED` oznacza wyłącznie detekcję obiektu. Unikalny indeks i transakcja chronią wpis oraz kolejkę przed duplikatami. Operacje czekają jako `WAITING_FOR_BACKEND`; brak działającego backendu nie jest zamaskowany jako synchronizacja.

Zdjęcia są przetwarzane lokalnie, oryginał galerii pozostaje nienaruszony. Przy śmierci procesu plik osierocony może przetrwać do następnego startu; wtedy jest sprzątany. Testy nie zastępują prób aparatu na różnych urządzeniach i długotrwałych testów.

[Warunki ML Kit](https://developers.google.com/ml-kit/terms) dotyczą także modeli i opisują metryki działania SDK. Licencja dokumentacji lub przykładów Apache 2.0 nie jest licencją własnościową modelu. Publiczne obrazy i ich atrybucje są w `SOURCES.md`. Własne zdjęcia i większa walidacja pozostają zaplanowane, zgodnie z decyzją użytkowniczki.
