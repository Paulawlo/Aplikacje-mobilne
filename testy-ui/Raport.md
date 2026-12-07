# Android 0.2.0 — interfejs i funkcje lokalne

Data: 5 grudnia 2026. Projekt: milestone 6. Natywna aplikacja Kotlin/Compose, bez osadzania HTML.

## Zakres

- Wspólny motyw róż/krem/śliwka, DM Sans, kwadratowe ikony i delikatne cienie. Dzień i noc można zmienić w nagłówku lub ustawieniach; wybór jest trwały.
- Ten sam pingwinek co w prototypie, przeniesiony jako warstwy SVG: oddech, mruganie i machanie. Pod postacią wyłącznie cień. Animacje korzystają z zegara animacji Compose, uwzględniającego systemową skalę animacji.
- Pierwszy start: wybór motywacji → ankieta → edytowalne propozycje trzech nawyków. Wybór można zmienić później. Propozycje wynikają z odpowiedzi, nie z modelu AI.
- „Dopasuj cele ponownie” zachowuje identyfikatory i historię. Istniejące cele zmieniają się od następnego poniedziałku, nowe nawyki działają od dziś. Odznaczenie propozycji nie archiwizuje istniejących nawyków. Aktualizacja nie uruchamia onboardingu nad istniejącymi danymi.
- Lista nawyków z wynikiem pod osobnym przyciskiem, oddzielną edycją i archiwizacją wymagającą potwierdzenia. Jeden zapis dziennie; później tylko podgląd. Historia ma filtry wszystkich, dzisiejszych i zarchiwizowanych wyników.
- Rzeczywiste przypomnienia z wyborem godziny, zgodą systemową Android 13+, kanałem powiadomień i próbnym powiadomieniem. Zwykłe przypomnienie jest wysyłane tylko przy zaplanowanym nawyku bez wpisu.
- Aparat, galeria, rzeczywisty ML Kit, cztery wyniki analizy i ręczny zapis zachowane. Model wykrywa papier i nie potwierdza czytania; punkty wynikają z deklaracji. Raport jakości modelu pozostaje w `../testy-ml/Raport.md`.

## Kontrole

Środowisko: emulator Google APIs API 26, Android SDK 35, JDK 17. Testy instrumentacyjne uruchomiono w oddzielnym pakiecie `pl.edu.pwr.penguin.preview`, z oddzielną bazą i ustawieniami.

- 13 testów JUnit: reguły i próg modelu, termin kolejnego przypomnienia, przejście czasu letniego, pomijanie dni wolnych, zarchiwizowanych nawyków i już zapisanych wyników.
- 12 testów instrumentacyjnych: poprzednie testy ML/Room i trzy nowe próby. Nowe próby sprawdzają zachowanie historii i identyfikatorów przy ponownym dopasowaniu, trwały motyw i anulowanie motywacji, rzeczywiste powiadomienie z workera oraz brak powiadomienia po zapisaniu wszystkich zaplanowanych wyników.
- Kontrola interfejsu na emulatorze: onboarding i zapis planu; motywy; formularz zachowujący 4 strony po zmianie motywu i anulowaniu aparatu; ręczny zapis; historia; anulowanie i potwierdzenie archiwizacji; zachowanie archiwalnych wyników; próbne powiadomienie; wybór godziny i odczyt po ponownym uruchomieniu.
- `assembleDebug`, `assembleDebugAndroidTest`, `testDebugUnitTest`, `lintDebug`. Lint: 0 błędów; ostrzeżenia obejmują wersje zależności, KAPT i zasady kopii danych.

Log instrumentacji: `instrumentation.txt`; końcowa kompilacja: `build.txt`; raporty jednostkowe: `junit/`; zrzuty ekranów: `screenshots/`.

Po instalacji aktualizacji zwykłego pakietu porównano wszystkie wiersze czterech tabel z kopią kontrolną sprzed aktualizacji: 3 nawyki, 3 wpisy, 3 operacje oczekujące i 0 zapisów analizy. Dane są identyczne. Wszystkie trzy dotychczasowe nawyki były już zarchiwizowane przed aktualizacją; dlatego ekran główny ma pustą listę, a wyniki pozostają w Historii. Potwierdzenie: `data-preservation.txt`.

Osobna kontrola zainstalowanego właściwego pakietu potwierdziła historię, ustawienia, polskie etykiety okna godziny i zmianę pikseli animowanej maskotki. Aplikację pozostawiono na ekranie głównym. Utworzone do testów pakiety `.preview` usunięto; zwykła aplikacja i jej baza pozostały. Log: `installed-app.txt`.

## Przypomnienia

WorkManager 2.9.1 przechowuje harmonogram. Zmiana godziny zastępuje przyszłe zlecenie; wyłączenie je anuluje. Po wykonaniu dodawany jest termin na kolejny dzień w lokalnej strefie. Zmiana zegara lub strefy przelicza termin. Próbne powiadomienie jest wysyłane niezależnie od wykonania nawyków, aby można było sprawdzić kanał.

Nie używamy dokładnych alarmów. Doze i oszczędzanie energii mogą opóźniać dostarczenie. Systemowe wymuszenie zatrzymania aplikacji może wstrzymać zadania do ponownego otwarcia. Nie wykonano wielodniowych prób na fizycznym telefonie ani kontroli dialogu zgody na API 33+.

## Firebase i zakres dalszego etapu

Przeszukanie „Aplikacje mobilne” wykazało reguły i konfigurację lokalnego emulatora Firestore w milestone 2, bez `google-services.json` i konfiguracji rzeczywistego projektu. Użytkowniczka potwierdziła brak projektu Firebase.

Grupy między urządzeniami, zaproszenia, wspólny stan pingwinka, grupowe reguły konsekwencji oraz wysyłanie kolejki do serwera wymagają osobnej integracji z autoryzacją i backendem. Nie utworzono projektu chmurowego ani nie włączono rozliczeń. Dane mają rzeczywisty stan lokalny; nie wyświetlamy pozorowanej synchronizacji.

## Użyte biblioteki

- [AndroidSVG 1.4](https://bigbadaboom.github.io/androidsvg/) — renderowanie warstw maskotki, Apache 2.0.
- [WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent) — trwała praca w tle.
- DM Sans — licencja OFL w `../licenses/DM-Sans-OFL.txt`.

Aktualny skrót APK jest w `../SHA256SUMS.txt`; historyczny raport pomiarów ML opisuje wcześniejszy pakiet i wcześniejsze czasy modelu.
