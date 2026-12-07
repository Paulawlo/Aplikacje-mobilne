# Pingwinek 0.5.0 — grupy, zaproszenia i demonstracja

Stan: 6 grudnia 2026. Aplikacja Android i publiczna demonstracja są opublikowane. Projekt `pingwinek-c547c` pozostaje bez włączonych rozliczeń (Spark). Nie dodano Cloud Functions, płatnego konta Google Play ani płatnego backendu.

## Korzystanie

- Demonstracja: https://pingwinek-c547c.web.app
- Zapis do testów: https://appdistribution.firebase.dev/i/388515ffe74bed29
- APK: `apk/Pingwinek-0.5.0-grupy-debug.apk` (versionCode 5, pakiet `pl.edu.pwr.penguin`).
- Samodzielna demonstracja HTML: `../../prototyp-do-udostepnienia/Tryb demonstracyjny.html`. Jest identyczna z `web/index.html` na Hosting.

W Androidzie otwórz zakładkę Grupa, utwórz konto e-mail/hasło i podaj nazwę widoczną dla znajomych. Możesz utworzyć grupę (maksymalnie 4 osoby, jedna grupa na konto) lub dołączyć kodem/linkiem. Administrator generuje zaproszenie: losowy kod 12 znaków, QR i udostępnianie linku. Zaproszenie jest jednorazowe i ważne 24 godziny. Kolejny kod jest osobnym zaproszeniem; wcześniejszy niewykorzystany kod pozostaje ważny do wykorzystania lub upływu terminu. Lista osób odświeża się na żywo. Można nadać uprawnienia administratora; ostatni administrator przed odejściem przekazuje uprawnienia. Odejście ostatniej osoby usuwa pustą grupę.

QR zawiera `https://pingwinek-c547c.web.app/dolacz#KOD`. Zainstalowana aplikacja odbiera App Link; bez niej otwiera się demonstracja z kodem, przyciskiem „Mam aplikację” oraz zapisem do testów i instrukcją instalacji. Oglądanie demonstracji nie zużywa kodu. Po instalacji wróć do pierwotnego zaproszenia — nie ma automatycznego przekazywania kodu przez instalację. Na starszym Androidzie może pojawić się wybór aplikacji; przycisk „Mam aplikację” korzysta również z własnego schematu Pingwinka.

Tester akceptuje zaproszenie App Distribution na koncie Google. Konto Pingwinka (e-mail/hasło) jest osobne. Użycie tego samego adresu jest możliwe. APK jest podpisane kluczem debug, przeznaczone do testów, nie jako wydanie sklepowe. Plik `.well-known/assetlinks.json` wiąże Hosting z podpisem aktualnego APK; po zmianie klucza trzeba uaktualnić fingerprint. Nie używamy wycofanych Firebase Dynamic Links.

## Zakres i prywatność

Grupy przechowują identyfikatory kont, nazwy wyświetlane, role i zaproszenia. E-mail nie znajduje się w dokumencie grupy. Dokładne wyniki, zdjęcia oraz tekst OCR nie są udostępniane grupie. Lokalne dane nie są przypisywane do konta ani przenoszone między urządzeniami: logowanie do grupy zachowuje dotychczasowe nawyki na danym urządzeniu.

Wspólne punkty, cykl życia pingwinka i synchronizacja prywatnych wpisów nadal nie są wdrożone. Istniejąca kolejka `pending_operations` nadal ma status oczekiwania na backend. Obecna aktualizacja wdraża tożsamość i członkostwo, nie pełne MVP. OCR oraz lokalne przepływy wersji0.4 pozostają dostępne; ich wcześniejsze raporty są historyczne i nie oznaczają nowej oceny skuteczności OCR na rzeczywistych zdjęciach.

Demonstracja obejmuje motywację, ankietę i cele, listę nawyków, edycję i archiwizację, wpisy ręczne, cztery scenariusze OCR dla trzech typów nawyków, wybór wyniku i potwierdzenie dnia, historię, ponowne dopasowanie celów, ustawienia przypomnienia oraz dzień/noc. Analiza OCR i grupa są jawnie przykładowe; HTML nie uruchamia ML Kit, nie tworzy kont i nie wysyła powiadomień. Dane HTML są lokalne w `sessionStorage` do zamknięcia karty; nie synchronizują się z Androidem.

## Bezpieczeństwo i koszty

Reguły Firestore w `backend/firestore.rules` kontrolują role, prywatność profili, maksymalny rozmiar grupy, jedną grupę na konto, atomowe dołączenie i odejście. W bazie przechowywany jest SHA-256 losowego kodu, nie kod jawny. Ważność opiera się o czas serwera, a wykorzystanie zaproszenia i członkostwo są zatwierdzane w tej samej transakcji. Hasło obsługuje Firebase Authentication; aplikacja nie zapisuje go w Room ani stanie utrwalanym formularza. Klucz publicznej konfiguracji Firebase nie jest hasłem; dostęp do danych chronią reguły.

Hosting, Authentication, Firestore i App Distribution korzystają z bezpłatnych limitów Spark. Rozliczenia są wyłączone. Przekroczenie limitów może ograniczyć dostępność usługi; aplikacja nie przełącza projektu na płatny plan. Odczyty listy osób zużywają limit Firestore. Brak płatnego harmonogramu usuwania zaproszeń: wykorzystane i wygasłe dokumenty nie dają dostępu, lecz pozostają w bazie do późniejszego porządkowania. Powiadomienia i OCR działają lokalnie.

## Sprawdzenie

- 30 testów jednostkowych: bez błędów; w tym format/host zaproszeń, losowanie kodów i odczyt QR do tego samego URL.
- 15 testów reguł Firestore w lokalnym emulatorze, w tym prywatność, atomowość, wygaśnięcie, limit osób i równoczesna próba wykorzystania kodu.
- 8 kontroli rzeczywistej usługi na dwóch tymczasowych kontach: tworzenie, dołączenie, aktualizacje na żywo, role, odejście i cofnięcie dostępu. Dane testowe usunięto.
- 9 kontroli interfejsu na emulatorach API26 i API35: link, rejestracja, grupa, kod/QR, dołączenie z drugiego emulatora, aktualizacja listy i restart. Dane kont testowych usunięto.
- 13 kontroli demonstracji oraz 6 kontroli onboardingu i ponownego planowania; brak błędów JavaScript i poziomego przewijania przy szerokości390px.
- `assembleDebug`, `testDebugUnitTest` i `lintDebug` zakończone poprawnie. Lint może zawierać ostrzeżenia; nie ma błędów blokujących.
- Publiczne `/`, `/dolacz` i `/.well-known/assetlinks.json`: HTTP200, zawartość identyczna z lokalną. Android15: domena `verified`.
- Aktualizacja głównego emulatora5580: 6 nawyków, 6 wpisów, 6 operacji oczekujących, 0 dowodów zdjęciowych. Każdy wiersz czterech tabel identyczny przed aktualizacją i po niej. Prywatne kopie bazy nie są dołączone do materiałów.

Dowody znajdują się w `groups/evidence/`, wyniki JUnit i lint w podkatalogach. Nie powtarzano całego wcześniejszego zestawu OCR urządzeniowo; jego wyniki dotyczą wersji0.4.

## Odtworzenie

JDK17 i SDK35: `gradlew.bat testDebugUnitTest lintDebug assembleDebug`. Do prób używaj pakietu `pl.edu.pwr.penguin.grouptest` i osobnych emulatorów. Nigdy nie czyść danych głównej instalacji podczas testów.

Testy reguł: w `tests/firestore` zainstaluj zależności zgodnie z package-lock, następnie z katalogu milestone7 uruchom `firebase emulators:exec --config firebase.json --only firestore --project demo-pingwinek-groups "node --test tests/firestore/groups.test.js"` (Java21+). Projekt `demo-` służy wyłącznie testom lokalnym. Wdrożenie reguł i strony do właściwego projektu: `firebase deploy --only firestore:rules,hosting --project pingwinek-c547c`.

Źródła wersji0.4 zachowano w `archive/Pingwinek-0.4.0-OCR-source.zip`; stare APK i raporty pozostają dostępne. Wydanie0.5 nie zmienia schematu Roomv2.
