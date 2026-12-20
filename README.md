# IO-gr6-SM
Aplikacja służąca do sortowania zbiorów danych różnymi algorytmami. Ma pomóc użytkownikowi w ocenie, która metoda może się najlepiej sprawdzić w konkretnych przypadkach oraz, oczywiście, w uporządkowaniu danych. Dane liczbowe są sortowane standardowo, natomiast tekstowe - leksykograficznie. Należy zaimplementować co najmniej 6 różnych metod sortowania. Aplikacja będzie dostępna poprzez GUI, a także jako zdalne API, dzięki czemu można zintegrować z istniejącymi narzędziami.
https://onedrive.live.com/:x:/g/personal/9ff7ef94c3e7582b/IQBtwnImKgpCSZXvDVkVMxjrARq8KtVqu__-_S9r9tJZoaA?rtime=35-n4GhK30g&redeem=aHR0cHM6Ly8xZHJ2Lm1zL3gvYy85ZmY3ZWY5NGMzZTc1ODJiL0lRQnR3bkltS2dwQ1NaWHZEVmtWTXhqckFScThLdFZxdV9fLV9TOXI5dEpab2FBP2U9VDFXd3Nl

## Budowanie aplikacji

Aplikację można zbudować lokalnie poleceniem Maven uruchomionym w katalogu
`iosortingmadness`:

```shell
mvn clean verify
```

Polecenie kompiluje kod, uruchamia testy i tworzy wykonywalny plik JAR w
`iosortingmadness/target/`.

Automatyczne budowanie jest skonfigurowane w GitHub Actions w pliku
`.github/workflows/ci.yml`. Uruchamia się przy pushu i pull requeście.
Po poprawnym buildzie paczkę można pobrać z zakładki **Actions**: otwórz
zakończony przebieg i pobierz artefakt `io-sorting-madness-jar`.

## Dokumentacja techniczna

Dokumentacja Javadoc generuje się automatycznie podczas `mvn verify` do
`iosortingmadness/target/site/apidocs/`. Opisuje między innymi publiczny
interfejs kontrolera `SortingController`.

W GitHub Actions dokumentacja jest dostępna do pobrania jako artefakt
`io-sorting-madness-javadoc` w szczegółach zakończonego przebiegu.

## REST API

Wyślij żądanie `POST` na `/api/sort`. Zbiór `values` musi być niepustą tablicą
jednego typu (`integer` albo `text`). `algorithms` musi zawierać od 1 do 6
obsługiwanych algorytmów: `bubble`, `insertion`, `selection`, `merge`, `quick`
lub `heap`. Dopuszczalne jest sortowanie tablicy obiektów według jednej
własności; w tym przypadku należy podać nazwę własności jako `column`
(również poprawne są aliasy `property`, `columnName` i `propertyName`).
Opcjonalne pole `iterationLimit` ogranicza liczbę zakończonych iteracji każdego
algorytmu; pominięcie pola lub wartość równa 0 albo mniejsza oznacza pełne
sortowanie. Po osiągnięciu dodatniego limitu odpowiedź zawiera aktualny zbiór,
który może być częściowo posortowany, ale zachowuje wszystkie elementy wejściowe.
Iteracją jest przebieg algorytmu bubble/insertion/selection, pełny etap łączenia
w merge sort, jedna partycja quicksort albo pojedyncza operacja kopcowania w
heap sort.

Przykład zatrzymania sortowania bubble po jednym przebiegu:

```json
{
  "dataType": "integer",
  "values": [4, 3, 2, 1],
  "algorithms": ["bubble"],
  "iterationLimit": 1
}
```

Wynikowy zbiór `sortedValues` będzie równy `[3, 2, 1, 4]`.

```json
{
  "dataType": "integer",
  "values": [8, 3, 5, 1],
  "algorithms": ["bubble", "quick"],
  "order": "ascending"
}
```

Odpowiedź zawiera osobny czas wykonania i posortowany zbiór dla każdego
wybranego algorytmu:

```json
{
  "results": [
    {
      "algorithm": "bubble",
      "executionTimeMs": 0.025,
      "sortedValues": [1, 3, 5, 8]
    },
    {
      "algorithm": "quick",
      "executionTimeMs": 0.018,
      "sortedValues": [1, 3, 5, 8]
    }
  ]
}
```

Przykład sortowania obiektów według kolumny `age`:

```json
{
  "column": "age",
  "values": [
    {"name": "Ada", "age": 30},
    {"name": "Bob", "age": 20}
  ],
  "algorithms": ["bubble", "merge"],
  "order": "ascending"
}
```
