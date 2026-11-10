# Walkthrough: how Garage Log works

A guide for me (and anyone reading) to explain this project in an interview. Read the code
file by file in this order: the small records, then `GarageLog`, `CsvStorage`, `ObdDecoder`, `Main`.

## The big idea: separate the jobs

| Part | Job | Knows about the keyboard? | Knows about files? |
|---|---|---|---|
| `FuelEntry`, `ServiceEntry` | hold one piece of data and refuse bad data | no | no |
| `GarageLog` | the calculations | no | no |
| `CsvStorage` | save and load | no | yes |
| `ObdDecoder`, `FaultGuide` | decode and explain OBD data | no | no |
| `Main` | the menu, talks to the user | yes | only through `CsvStorage` |

Because `GarageLog` and `ObdDecoder` know nothing about the keyboard or files, the tests can use them
directly with no typing and no files. That is the main reason for this split.

## Java ideas used, and where

- **record** (`FuelEntry`, `ServiceEntry`, `Reminder`): a short way to write a small data class that cannot change.
  The compact constructor validates input, so a wrong object can never exist.
- **Collections** (`GarageLog`): `ArrayList` keeps entries in order. `LinkedHashMap` in `reminders()` keeps only
  the newest service per job name (key = lower-case description). `List.copyOf` hands out read-only copies.
- **Exceptions**: bad input throws `IllegalArgumentException` (a programming-level "you gave me bad data").
  Problems with files are `IOException`. `CsvStorage.load` catches parsing errors and re-throws one clear
  `IOException` that includes the line number.
- **I/O** (`CsvStorage`): `Files.readAllLines`, `Files.write`, UTF-8, `Path`. A missing file means an empty log.
- **enum** (`CoolantZone`): a fixed set of values (COLD, NORMAL, HOT, DANGER), each with a text label.
- **Optional / OptionalDouble / OptionalInt**: "there might be no answer" (for example, average consumption
  with only one fill-up) without returning `null`.
- **switch with arrows** (`Main`, `CsvStorage`): the modern `case "1" -> ...` form.
- **Static utility classes** (`ObdDecoder`, `FaultGuide`): private constructor, only static methods.

## The calculations

**Consumption.** Fill the tank completely each time. Liters added at fill-up N were used since fill-up N-1:
`liters / (odometer_N - odometer_N-1) * 100`. Example: 30 L over 500 km is 6.0 L/100 km.
The average uses total liters (without the first fill-up) divided by total km.

**Reminders.** For each job, only the newest entry counts. `kmLeft = nextDueKm - currentKm`.
Shown if `kmLeft <= 1000`. Negative means overdue.

**Coolant temperature.** The adapter answers `41 05 7B`. `41` means "answer to mode 01", `05` is the value
asked for (coolant temperature), `7B` is the data. `0x7B` = 123, and the standard says to subtract 40,
so 83 °C. The offset exists so the single byte (0 to 255) can show -40 to 215 °C.

**Fault codes.** Two bytes, for example `01 01`. The top two bits of byte 1 choose the letter
(`00` P, `01` C, `10` B, `11` U). The next two bits are the first digit, the low four bits are the second
digit (in hex), and byte 2 gives the last two characters. So `01 01` is `P0101`, and `C1 00` is `U0100`.

## How I would answer common questions

**Why a record and not a normal class?** The entries are plain data that never changes after creation.
A record gives me the constructor, getters, equals and toString for free, and the compact constructor
validates input.

**Why does `GarageLog` not read from the keyboard?** So it can be tested alone. `Main` is the only class
that touches `System.in`.

**What happens if the data file is damaged?** `CsvStorage.load` throws an `IOException` with the file and line
number, and `Main` prints it and stops instead of overwriting the file with an empty log.

**Why `;` and not `,` in the file?** Descriptions can contain commas. `ServiceEntry` replaces any `;` typed
by the user, so the separator stays unambiguous. A real CSV library would handle quoting; that is a possible
improvement.

**What are the weaknesses?** Consumption needs full-tank fill-ups. Only one car. No database. The temperature
zones are guesses until I check them against my car's manual. The tests use a tiny home-made runner rather than JUnit.

**What would I improve first?** Switch the tests to JUnit 5 with Maven, store data in SQLite through JDBC,
then read live data from my OBD-II adapter.

**Did you write this alone?** I built it while learning Java, with AI assistance (Claude), and I went through
each file to understand it. The design and the car-specific ideas (°C zones, guided repair steps, battery health) are mine.

## Exercises (do these before the interview)

1. Add a new fault code to `FaultGuide` (for example P0128, coolant below thermostat temperature) and a test for it.
2. Change `DUE_SOON_KM` to 500 and see which tests fail. Why those?
3. Add a "total km driven" line to the report.
4. Make `CoolantZone` thresholds depend on a setting instead of constants.
5. Break `CsvStorage` on purpose (delete a column from the file) and read the error message.
