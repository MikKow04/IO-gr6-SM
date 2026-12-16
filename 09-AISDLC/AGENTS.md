# Repository Guidelines

`sport-rental` is a console application for running a sports equipment rental: browsing equipment, renting, returns, and fee calculation. Java 17, Maven wrapper, JUnit 5. User-facing strings are in Polish.

## Project Structure & Module Organization

- `src/main/java/pl/put/io/rental/domain` — equipment, customers, rentals, and `FeeCalculator`; depends on nothing else.
- `src/main/java/pl/put/io/rental/app` — `RentalService` (use cases) and repository interfaces.
- `src/main/java/pl/put/io/rental/infra` — in-memory repositories and `CsvLoader` for seed data.
- `src/main/java/pl/put/io/rental/cli` — console UI and the `Main` entry point.
- `src/main/resources/*.csv` — seed data (semicolon-separated, amounts in grosze).
- `src/test/java` — tests mirror the main packages.
- `tools/install-codex-llmlab.ps1` — one-off setup script for the Codex CLI; not part of the build.

## Build, Test, and Development Commands

| Command | Purpose |
|---|---|
| `./mvnw test` (Windows: `mvnw.cmd test`) | Run unit tests |
| `./mvnw -q package -DskipTests` | Build the executable jar |
| `java -jar target/sport-rental-1.0-SNAPSHOT.jar` | Run the app |
| `echo list \| java -jar target/sport-rental-1.0-SNAPSHOT.jar` | Pipe commands via stdin; `help` lists all commands |

The `next <days>` command advances the app's clock, which is how you verify multi-day returns.

## Coding Style & Naming Conventions

- 4-space indentation; standard Java naming (camelCase methods, PascalCase types). No formatter or linter is configured, so match the existing style.
- Domain entities are records; use their accessors (`equipment.id()`, `rental.equipmentId()`).
- Amounts are `long` values in grosze (cents) — never `double`.
- The current date is injected into `RentalService` through `Supplier<LocalDate>` so tests are clock-independent. Do not call `LocalDate.now()` in business logic.
- User-facing messages and errors are in Polish; code comments and Javadoc are in English.
- `.gitattributes` pins line endings: LF for `mvnw`, CRLF for `.cmd`/`.ps1`.

## Testing Guidelines

- JUnit 5 (Jupiter 5.11) run by Surefire; use `./mvnw test` (on Windows: `.\mvnw.cmd -q test` — quiet mode, prints only errors and the summary).
- Tests live in `src/test/java`, in the same package as the class under test.
- Test classes are package-private and named `<ClassName>Test`; test methods are verb-first camelCase sentences, e.g., `returnOnTheSameDayCountsAsOneDay`.
- Prefer pure unit tests using the in-memory repositories from `infra` with fixed injected dates.
- No coverage threshold is enforced; keep new behavior covered.

## Commit & Pull Request Guidelines

- Commit messages are short, imperative, in Polish, and end with the issue number (see "Sposób pracy").
- PRs: describe what changed and why, link related issues, show console output for CLI changes, and confirm `./mvnw test` passes before review.

## Sposób pracy

- Repozytorium: GitHub, `MikKow04/ai-sdlc-app`. Issues i pull requesty obsługuj przez `gh`.
- Każda zmiana zaczyna się od issue. Gałąź: `ticket/<nr>-<krótki-opis>`, np. `ticket/3-kara-za-spoznienie`.
- Implementacja metodą TDD: najpierw test, który nie przechodzi.
- Kod, nazwy i komentarze po angielsku. Komunikaty dla użytkownika po polsku.
- Commity po polsku, w trybie rozkazującym, z numerem issue: `Dodaj karę za spóźniony zwrot (#3)`.
- Nie zmieniaj istniejących testów, żeby przeszły. Nie commituj na `main`, nie scalaj pull requestów.

