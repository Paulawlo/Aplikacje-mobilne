# Dodanie własnych zdjęć

Publiczny zestaw jest tylko próbą wstępną. Przygotuj co najmniej 40 nowych zdjęć: 20 do kalibracji oraz 20 do końcowego sprawdzenia, po połowie pozytywnych i negatywnych w każdej części. To praktyczny plan zbierania próbek, a nie obietnica wystarczającej mocy statystycznej.

**Pozytywne:** prawdziwe otwarte strony, książki i gazety, na biurku, łóżku i w dłoni; światło dzienne i sztuczne; jasne i ciemne tło. Zapisz także trudne przypadki: cień, mały fragment strony, kąt i lekkie poruszenie.

**Negatywne:** kubek, telefon, buty, biurko bez papieru, tkaniny i podobne faktury. Dodatkowo osobno oceniaj trudne przypadki semantyczne: pusta kartka, plakat, wydruk i zdjęcie ekranu. Model wykrywa papier — nie można uczciwie nazwać pustej kartki błędem detekcji papieru, choć nie jest potwierdzeniem czytania.

Nie używaj zdjęć z danymi osobowymi. Nie przenoś tej samej książki, kadru ani zmienionej kopii tego samego zdjęcia pomiędzy kalibracją i sprawdzeniem. Najpierw ustal podział, a etykiety oczekiwane wpisz przed uruchomieniem modelu. Po zobaczeniu wyników końcowych nie dostrajaj do nich progu.

## Automatyczny zestaw

1. Umieść obrazy w `app/src/androidTest/assets/corpus/` z unikalnymi nazwami.
2. Dopisz rekordy do `manifest.json`: `id`, `split` (`calibration` lub `validation`), `expected` (`PAPER` lub `OTHER`), `file`, `source`, `author`, `license`, `sha256`. Przykład znajduje się w `szablon-wlasnych-prob.csv`. Dopisz tło, oświetlenie i model telefonu jako własne pola opisowe.
3. Oryginałów nie przekształcaj po obliczeniu SHA-256. W PowerShell: `Get-FileHash -Algorithm SHA256 .\zdjecie.jpg`.
4. Zbuduj i uruchom `-PpenguinApplicationId=pl.edu.pwr.penguin.m7test :app:connectedDebugAndroidTest` na oddzielnym emulatorze testowym, nigdy na instalacji z własną historią. Test modelu używa tego samego dekodowania, EXIF i klienta co aplikacja.
5. Pobierz wyniki z emulatora. Z katalogu projektu, gdzie `adb` jest dostępne w PATH:

```powershell
adb exec-out run-as pl.edu.pwr.penguin.m7test cat files/ml-evaluation.jsonl | Set-Content -Encoding utf8 .\ml-m6\raw-results.jsonl
python .\ml-m6\evaluate.py
```

Przy wielu urządzeniach dodaj `-s IDENTYFIKATOR` po `adb`. Zachowaj poprzedni raport i pomiary w osobnym katalogu, zanim zastąpisz pliki nowymi wynikami.

6. Skrypt wybiera próg wyłącznie na podstawie `calibration`; zestaw `validation` służy wyłącznie do raportu. Jeśli próg ulegnie zmianie, przenieś go do `PaperPolicy.POSITIVE_THRESHOLD`, nadaj nową wersję polityki i ponownie uruchom testy. Nie podmieniaj tylko wartości w raporcie.

## Próby w aplikacji

Na emulator przeciągnij wybrane zdjęcie, a następnie użyj Galeria → Downloads. Wykonaj też rzeczywiste zdjęcie aparatem emulatora lub telefonu. Sprawdź anulowanie, obrót, ponowienie, brak internetu i dwukrotny zapis. Po pierwszym wpisie dziennym użyj innego nawyku testowego — historia pozostaje tylko do odczytu.

Zmierz czas od rozpoczęcia przygotowania obrazu do wyniku; pierwszą analizę w procesie zanotuj oddzielnie. W raporcie podawaj liczebność obu klas, fałszywe akceptacje, jednoznaczne fałszywe odrzucenia oraz niepewności osobno. Sam brak fałszywych akceptacji w małej próbie nie potwierdza bezpieczeństwa ani wysokiej jakości modelu.
