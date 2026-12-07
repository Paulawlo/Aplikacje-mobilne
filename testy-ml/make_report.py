from pathlib import Path
import json,statistics,hashlib,html,re,zipfile,xml.etree.ElementTree as ET
base=Path(__file__).parent
root=base.parent
summary=json.loads((base/'summary.json').read_text(encoding='utf-8'))
rows=[json.loads(line) for line in (base/'raw-results.jsonl').read_text(encoding='utf-8-sig').splitlines() if line.strip()]
apk=root/'apk/Pingwinek-M6-debug.apk'
digest=hashlib.sha256(apk.read_bytes()).hexdigest()
with zipfile.ZipFile(apk) as z:
    model=next(i for i in z.infolist() if i.filename.startswith('assets/mlkit_label_default_model/') and i.file_size>1000000)
times=[r['elapsed_ms'] for r in rows]
cal=summary['splits']['calibration'];val=summary['splits']['validation']
table='| Część / klasa | Pozytywny | Negatywny | Niepewny | Błąd |\n|---|---:|---:|---:|---:|\n'
for split,label in [('calibration','Kalibracja'),('validation','Sprawdzenie')]:
    for kind,name in [('PAPER','papier'),('OTHER','inne obiekty')]:
        c=summary['splits'][split][kind]
        table+=f"| {label} / {name} | {c['POSITIVE']} | {c['NEGATIVE']} | {c['UNCERTAIN']} | {c['ERROR']} |\n"
text=f'''# Milestone 6 — raport prób

Data: 5 grudnia 2026. Środowisko: osobny emulator Android API {rows[0]['api']}, {rows[0]['device']}, x86_64. Model dołączony do APK; Wi‑Fi i transmisja danych wyłączone przed pierwszą próbą. To pomiary na emulatorze, nie obietnica czasu na telefonie.

## Model, zakres i próg

`com.google.mlkit:image-labeling:17.0.9` (bundled), minSdk aplikacji 26. [Dokumentacja producenta](https://developers.google.com/ml-kit/vision/image-labeling/android) podaje minimum API 23 i około 5,7 MB przyrostu rozmiaru dla wariantu dołączonego. Gotowy testowy APK ma **{apk.stat().st_size/1024/1024:.1f} MiB**; obejmuje kod Compose/Room i biblioteki natywne dla różnych architektur. W APK znajduje się model `{model.filename}` o rozmiarze **{model.file_size:,} bajtów**.

Używamy etykiety **Paper**, indeks 273 na [oficjalnej liście etykiet](https://developers.google.com/ml-kit/vision/image-labeling/label-map). Nie ma na niej Book. Nie przyjmujemy Paper, Fiction ani Comics za dowód przeczytania książki; do akceptacji detekcji używana jest tylko dokładna etykieta Paper, która rzeczywiście pojawiła się w próbnych obrazach.

Próg akceptacji: **{summary['threshold']:.2f}**, wersja polityki `{rows[0]['policy']}`. Kandydaci: {', '.join(map(str,summary['candidates']))}. Wybór używa wszystkich sześciu próbek kalibracyjnych: maksymalizuje `TP - 5×FP`, a przy remisie wybiera wyższy próg. Dane sprawdzające nie są wejściem tego wyboru. To reguła pilotażowa na małej próbie, nie próg zatwierdzony do produkcji.

Paper od 0,35 do progu oznacza niepewność. Poniżej 0,35, przy pewnej etykiecie innego obiektu (co najmniej 0,70), wynik jest negatywny; w pozostałych przypadkach niepewny. Błąd odczytu lub zadania SDK jest osobnym stanem. Klient SDK zbiera etykiety od 0,10, aby raport mógł pokazać również niższe pewności.

## Zestaw i wyniki

**12 niezależnych obrazów:** 6 do kalibracji (3 pozytywne, 3 negatywne) oraz 6 do sprawdzenia (3 pozytywne, 3 negatywne). Nie użyto przekształconych kopii pomiędzy częściami. Podział i SHA-256 są w `manifest.csv`; etykiety oczekiwane wpisano przed wykonaniem modelu. Pozytywne obrazy obejmują otwartą książkę przy oknie, gazety na różnych tłach i skany drukowanych stron. Rzeczywiste warunki fotografowania publicznych źródeł nie są w pełni znane; nie przypisujemy im pomiarów oświetlenia.

{table}

W części sprawdzającej: **{val['PAPER']['POSITIVE']}/3** pozytywne obrazy zaakceptowane; **{val['false_accepts']}/3** fałszywych akceptacji obrazów negatywnych. Jednoznacznych fałszywych odrzuceń: **{val['false_rejects_strict']}**, ale **{val['positive_not_accepted']}/3** obrazów pozytywnych nie otrzymało akceptacji, bo były niepewne. Przy liczeniu każdej nieakceptacji jako FN daje to 2 FN i czułość 33,3%. Tych liczb nie należy przedstawiać jako wysokiej skuteczności ani zabezpieczenia przed oszustwem.

Wniosek: domyślny model słabo pokrywa ten przypadek użycia. Analiza pozostaje opcjonalna; ręczny zapis daje punkty według zadeklarowanych stron i ma osobny, uczciwy status. Potrzebne są własne próby terenowe zgodnie z `Wlasne zdjecia.md`.

## Czas

Mierzono przygotowanie obrazu, utworzenie klienta i wykonanie modelu. Pierwszy obraz w procesie: **{times[0]} ms**. Cały zestaw: średnia **{statistics.mean(times):.1f} ms**, mediana **{statistics.median(times):.1f} ms**, zakres **{min(times)}–{max(times)} ms**. Część sprawdzająca: średnia **{val['mean_ms']} ms**. Wyświetlanie aparatu, kopiowanie obrazu z galerii oraz czas decyzji użytkownika nie są częścią tej miary.

## Testy implementacji

- 8 testów JUnit: reguły nawyków, granice progów, inne etykiety, brak etykiet i niepoprawne pewności — bez błędów.
- 9 testów instrumentacyjnych API 26 — bez błędów: model na 12 obrazach offline; jednoczesny zapis; atomowość kolejki; uszkodzony obraz; kontrolowana awaria zadania modelu i zamknięcie klienta; sprzątanie; migracja v1→v2; pełny przepływ galerii, pozytywny i ręczny zapis; odzyskanie po przerwanej analizie.
- 16 scenariuszy HTML: cztery wyniki × dwa tryby × dwie szerokości (320 i 390 px), walidacja, zachowanie liczby stron, pojedynczy zapis, status i brak żądań sieciowych — bez błędów.
- Osobna próba natywnego interfejsu: uruchomienie i anulowanie aparatu systemowego, zachowanie 4 stron, zapis ręczny z 8 pkt i oznaczeniem bez weryfikacji, ponowny odczyt po `force-stop` — potwierdzone. Początkowa konfiguracja emulatora bez nawigacji systemowej wywoływała błąd `com.android.systemui`; poprawiono profil emulatora przed końcową próbą. Aplikacji nie przypisujemy błędu procesu systemowego.
- Strona wyboru: trzy samodzielne prototypy M3/M5/M6 otwierają się, także z wybranym trybem nocnym.
- `assembleDebug`, `assembleDebugAndroidTest`, `testDebugUnitTest`, `lintDebug`: zakończone poprawnie. Lint zgłasza ostrzeżenia dotyczące m.in. nowszych wersji zależności, KAPT i brakującej ikony launchera; brak błędów lint. Nie są to testy jakości modelu.

Surowe logi: `build-output.txt`, `instrumentation-output.txt`, `prototype-output.txt`; raporty XML: `raporty/`. `wyniki.csv` zawiera każdą próbkę z pewnością Paper, najważniejszymi etykietami i czasem; `raw-results.jsonl` przechowuje pełny zwrócony zestaw etykiet.

## Spójność i prywatność

SHA-256 APK: `{digest}`.

Analiza zapisuje metadane bez zdjęcia. Nie nazywamy wyniku zweryfikowanym nawykiem: status `OBJECT_DETECTED` oznacza wyłącznie detekcję obiektu. Unikalny indeks i transakcja chronią wpis oraz kolejkę przed duplikatami. Operacje czekają jako `WAITING_FOR_BACKEND`; brak działającego backendu nie jest zamaskowany jako synchronizacja.

Zdjęcia są przetwarzane lokalnie, oryginał galerii pozostaje nienaruszony. Przy śmierci procesu plik osierocony może przetrwać do następnego startu; wtedy jest sprzątany. Testy nie zastępują prób aparatu na różnych urządzeniach i długotrwałych testów.

[Warunki ML Kit](https://developers.google.com/ml-kit/terms) dotyczą także modeli i opisują metryki działania SDK. Licencja dokumentacji lub przykładów Apache 2.0 nie jest licencją własnościową modelu. Publiczne obrazy i ich atrybucje są w `SOURCES.md`. Własne zdjęcia i większa walidacja pozostają zaplanowane, zgodnie z decyzją użytkowniczki.
'''
(base/'Raport.md').write_text(text,encoding='utf-8')
def plain(value):return html.unescape(re.sub('<[^>]+>','',value)).replace('|','/')
sources='# Źródła obrazów pilotażowych\n\nObrazy nie były retuszowane. Dla Wikimedia pobrano podgląd o szerokości do 1280 px. Oryginalne metadane zapisano w `metadata-*.json`; pliki trafiają wyłącznie do pakietu testów Androida.\n\n| Plik | Autor | Licencja | Strona źródłowa |\n|---|---|---|---|\n'
for i in range(6):
    meta=json.loads((base/f'metadata-{i}.json').read_text(encoding='utf-8'));info=next(iter(meta['query']['pages'].values()))['imageinfo'][0];extra=info['extmetadata']
    author=plain(extra.get('Artist',{}).get('value','Unknown'))
    license=extra.get('LicenseShortName',{}).get('value','See source');license_url=extra.get('LicenseUrl',{}).get('value','')
    license=f'[{license}]({license_url})' if license_url else license
    sources+=f"| paper-{i}.jpg | {author} | {license} | [Wikimedia Commons]({info['descriptionurl']}) |\n"
for name,author,license in [('coffee.png','Rachel Michetti','CC0'),('astronaut.png','NASA','Domena publiczna'),('chelsea.png','Stefan van der Walt','CC0'),('rocket.jpg','SpaceX','Domena publiczna'),('camera.png','Lav Varshney','CC0'),('hubble_deep_field.jpg','NASA / ESA / HubbleSite','Atrybucja NASA / ESA; zobacz stronę obrazu')]:
    sources+=f'| {name} | {author} | {license} | [scikit-image — dokumentacja i źródła](https://scikit-image.org/docs/stable/api/skimage.data.html) |\n'
sources+='\nDla zdjęcia Hubble podajemy autorstwo również przy dalszym udostępnianiu. [Oryginalna strona HubbleSite](https://hubblesite.org/contents/media/images/2012/37/3091-Image.html). [Licencja CC0](https://creativecommons.org/publicdomain/zero/1.0/). Zdjęcia osób służą wyłącznie próbom klasyfikacji obiektów; nie są używane jako identyfikacja ani rekomendacja.\n'
(base/'SOURCES.md').write_text(sources,encoding='utf-8')
print('Written report, metrics and source attributions.')
