---
name: write-issue
description: Zamienia wymaganie użytkownika na issue w repozytorium GitHub. Użyj, gdy użytkownik podaje nowe wymaganie lub prosi o założenie zgłoszenia.
---

# Wymaganie → issue

Jedynym rezultatem jest issue — nie implementuj zmiany, nie commituj i nie twórz gałęzi, jeśli użytkownik o to nie poprosi.

1. Przeczytaj wymaganie. Jeśli brakuje w nim liczb, granic albo zachowania w przypadkach brzegowych, zapytaj użytkownika, zanim założysz issue. Nie zgaduj.
2. Sprawdź, czy nie ma już otwartego issue o tej samej sprawie: `gh issue list --state open`.
3. Sprawdź w kodzie, których klas dotyczy zmiana (bez ich modyfikowania).
4. Załóż issue poleceniem `gh issue create --title "<tytuł>" --body-file <plik>` z treścią według szablonu.
5. Podaj użytkownikowi numer i adres issue oraz nazwę gałęzi dla implementacji: `ticket/<nr>-<krótki-opis>`, np. `ticket/3-kara-za-spoznienie`.

## Szablon treści

```markdown
## Cel
<jedno, dwa zdania: co i po co, z perspektywy wypożyczalni>

## Kryteria akceptacji
- [ ] <warunek z konkretnymi liczbami: dane wejściowe → oczekiwany wynik>
- [ ] <przypadek brzegowy: wartość dokładnie na granicy reguły>

## Zakres
<klasy, których dotyczy zmiana; czego NIE zmieniamy>
```

Tytuł: krótki, w trybie rozkazującym, po polsku, np. „Nalicz karę za spóźniony zwrot”.
