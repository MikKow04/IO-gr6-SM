# Wypożyczalnia sprzętu sportowego

Aplikacja konsolowa do obsługi wypożyczalni: przegląd sprzętu, wypożyczenia, zwroty i naliczanie opłat.

## Wymagania

JDK 17 lub nowszy. Maven nie jest potrzebny, projekt ma Maven Wrapper.

## Budowanie i testy

```sh
./mvnw test        # Linux/macOS
mvnw.cmd test      # Windows
```

## Uruchomienie

```sh
./mvnw -q package -DskipTests
java -jar target/sport-rental-1.0-SNAPSHOT.jar
```

Polecenia można też przekazać na standardowe wejście, np. `echo list | java -jar target/sport-rental-1.0-SNAPSHOT.jar`.
Lista poleceń: `help`. Polecenie `next <dni>` przesuwa bieżącą datę, co pozwala sprawdzić zwroty po kilku dniach.

## Struktura

| Pakiet | Zawartość |
|---|---|
| `pl.put.io.rental.domain` | Sprzęt, klienci, wypożyczenia i obliczanie opłat; bez zależności od reszty |
| `pl.put.io.rental.app` | `RentalService` (przypadki użycia) i interfejsy repozytoriów |
| `pl.put.io.rental.infra` | Repozytoria w pamięci i wczytywanie danych startowych z CSV (`src/main/resources`) |
| `pl.put.io.rental.cli` | Konsola i punkt wejścia `Main` |

Kwoty są w groszach (`long`). Bieżąca data trafia do `RentalService` z zewnątrz, dzięki czemu testy nie zależą od zegara.

## Zasady naliczania opłat

- Opłata to stawka dzienna sprzętu razy liczba dni od wypożyczenia do zwrotu.
- Zwrot w dniu wypożyczenia liczy się jako 1 dzień. Przy wcześniejszym zwrocie płaci się tylko za wykorzystane dni.
