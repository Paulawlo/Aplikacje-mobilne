> Publikacja GitHub: pliki APK i lokalne narzędzia pozostają poza Gitem. Aktualną wersję testową pobierzesz przez [Firebase App Distribution](https://appdistribution.firebase.dev/i/388515ffe74bed29); wcześniejsze wersje możesz zbudować ze źródeł. `SHA256SUMS.txt` obejmuje pliki danego commita, bez samego manifestu.

# Pingwinek — milestone 6

Samodzielny projekt Android: lokalna analiza zdjęć przez **ML Kit Image Labeling 17.0.9**, aparat i galeria, cztery rezultaty oraz zapis w Room. Kroki i sen są wpisywane ręcznie. Czytanie można zapisać z analizą papieru albo ręcznie, bez weryfikacji zdjęciem. W obu przypadkach punkty wynikają z zadeklarowanej liczby stron.

**Granica funkcji:** model rozpoznaje papier, a nie przeczytanie książki. Na oddzielnej próbie sprawdzającej wykrył papier na 1 z 3 zdjęć pozytywnych. Analiza jest opcjonalna; pozostałe wyniki nie odbierają możliwości zapisania nawyku.

## Interfejs Android 0.2.0

Natywne ekrany Compose mają wspólną paletę różu, kremu i śliwki, kwadratowe ikony i animowanego pingwinka z samym cieniem. Działają: onboarding, wybór motywacji, ankieta i edytowalne propozycje trzech nawyków, tryb dzień/noc, lista nawyków, zapis i podgląd wyniku, edycja, potwierdzenie archiwizacji oraz filtry historii.

Aktualizacja zachowuje bazę. Jeśli masz już nawyki, aplikacja otwiera ekran **Twój dzień**. W **Ustawienia → Dopasuj cele ponownie** można przejść ankietę bez usuwania historii. Nowe cele istniejących nawyków zaczynają działać od następnego poniedziałku; nowe nawyki od razu. Odznaczenie nawyku w propozycjach nie archiwizuje dotychczasowego nawyku.

**Ustawienia → Przypomnienia** pozwalają włączyć rzeczywiste powiadomienia i ustawić godzinę. Przypomnienie pojawia się tylko wtedy, gdy pozostał zaplanowany na dziś nawyk bez wpisu. Przycisk **Wyślij próbne przypomnienie** pozwala sprawdzić zgodę i kanał powiadomień. Android 13+ wymaga zgody użytkownika; oszczędzanie energii może opóźniać dostarczenie. Harmonogram obsługuje WorkManager, bez uprawnienia do dokładnych alarmów.

Grupy i synchronizacja nadal wymagają utworzenia i skonfigurowania projektu Firebase. W folderze jest konfiguracja emulatora z M2, ale nie ma rzeczywistego projektu. Aplikacja nie pozoruje połączenia. Raport aktualizacji: `testy-ui/Raport.md`.

## Android Studio i emulator

1. W Android Studio wybierz **Open** i otwórz **ten folder `milestone6`**, zawierający `settings.gradle.kts`.
2. W ustawieniach Gradle wybierz **JDK 17**. Zainstaluj Android SDK Platform **35**. Pierwsza synchronizacja Gradle wymaga internetu do pobrania bibliotek.
3. W Device Manager utwórz emulator **API 26 lub nowszy**, z profilem telefonu Pixel i Google APIs. Włącz aparat emulowany lub kamerę hosta, jeśli chcesz robić zdjęcia. Model jest dołączony do APK i po instalacji nie wymaga internetu.
4. Wybierz moduł **app**, emulator i kliknij **Run**. Nawyki i historia pozostają w Room po zamknięciu aplikacji. To rzeczywista aplikacja, więc jej dane nie znikają przy odświeżaniu jak w HTML.
5. Otwórz Czytanie → Dodaj wynik → podaj np. **4** strony → Zrób zdjęcie lub Galeria. Po analizie wybierz zapis z analizą albo zapis ręczny. Dla celu 5 stron wynik 4 daje **8 pkt**.

Do prób galerii przeciągnij zdjęcia z `app/src/androidTest/assets/corpus` na emulator; pojawią się w katalogu Downloads. Jeśli selektor nie pokazuje ich od razu, otwórz boczne menu i **Downloads**. `paper-5.jpg` był rozpoznawany jako papier w zapisanej próbie. Wynik innego zdjęcia lub urządzenia może się różnić.

## Polecenia

W terminalu otwartym w tym folderze, z JDK 17 i Android SDK:

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

Testy instrumentacyjne tworzą nawyki i wpisy, więc uruchamiaj je w osobnej aplikacji testowej lub na osobnym emulatorze. Osobny identyfikator zachowuje bazę zwykłej aplikacji:

```powershell
.\gradlew.bat -PpenguinApplicationId=pl.edu.pwr.penguin.preview :app:connectedDebugAndroidTest
```

Zestaw obrazów jest dołączany wyłącznie do pakietu testów.

Na tym komputerze narzędzia są dostępne dwa katalogi wyżej:

```powershell
$env:JAVA_HOME = (Resolve-Path '..\..\.local-tools\jdk').Path
$env:ANDROID_HOME = (Resolve-Path '..\..\.local-tools\android-sdk').Path
$env:GRADLE_USER_HOME = (Resolve-Path '..\..\.local-tools\gradle-home').Path
.\gradlew.bat :app:assembleDebug
```

Jeśli Android Studio nie wykrywa SDK, ustaw powyższy katalog w **SDK Location**. Lokalny `local.properties` jest pomijany przez Git i nie musi być udostępniany.

## Pliki do obejrzenia

- `Prototyp.html` — samodzielna demonstracja stanów; ustawienia scenariusza znajdują się pod prototypem. HTML nie uruchamia ML Kit.
- `apk/Pingwinek-M6-debug.apk` — gotowy testowy APK. Android Studio może go zainstalować przez **Profile or Debug APK**, a zwykłe Run buduje aplikację ze źródeł.
- `Stan implementacji.md` — zakres, przepływ danych i ograniczenia.
- `testy-ml/Raport.md` — próg, macierz wyników, pomiary, komendy i ograniczenia prób.
- `testy-ml/wyniki.csv`, `raw-results.jsonl`, `manifest.csv` — pomiary i źródła zdjęć.
- `testy-ml/Wlasne zdjecia.md` — instrukcja dołożenia własnych, oddzielnych prób.

Wpis, zapis analizy i operacja oczekująca na wysłanie trafiają do jednej transakcji. **Wysyłanie do serwera nie jest zaimplementowane**: projekt nie ma autoryzacji ani skonfigurowanego backendu. Kolejka zachowuje status i czeka na integrację kolejnego etapu. Nigdy nie oznaczamy wykrycia papieru jako dowodu przeczytania książki.
