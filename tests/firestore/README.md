# Testy reguł Firestore

`npm test` uruchamia 15 testów aktualnych grup z `backend/firestore.rules`. `npm run test:rc1` sprawdza 12 testów historycznego modelu RC1 na osobnym pliku `fixtures/firestore-rc1.rules`; nie nadpisuje bieżących reguł. `npm run test:all` wykonuje oba zestawy po kolei.

Z katalogu milestone7, po `npm install --prefix tests/firestore`, uruchom:

```powershell
.\tests\firestore\node_modules\.bin\firebase.cmd emulators:exec --config firebase.json --only firestore --project demo-pingwinek-groups "npm --prefix tests/firestore run test:all"
```

Wymagana Java 21 lub nowsza dla obecnego emulatora. Port 8180 jest lokalny. Identyfikator `demo-` służy wyłącznie testom; polecenie nie wdraża reguł do prawdziwego Firebase. Ostrzeżenie o drugim projekcie `demo-pingwinek-m7` dotyczy izolowanego historycznego zestawu RC1, nie płatnej usługi.
