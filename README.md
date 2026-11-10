# Garage Log

A small Java console app for keeping track of a car: fuel fill-ups, services, reminders, and a few
OBD-II tools (coolant temperature in °C with colour zones, and step-by-step help for common fault codes).

**Status:** v0.1, a learning project. Built while learning Java, with AI assistance (Claude).
Every file is explained in [WALKTHROUGH.md](WALKTHROUGH.md) so I can say what each part does and why.

## What it does

- Add fill-ups and calculate fuel consumption (L/100 km) between them
- Add services (oil change, brakes ...) with a "next due at" kilometre value and get reminders when due soon or overdue
- Save everything to a plain text file (`garage-log.csv`) and load it again on the next start
- Decode an OBD-II coolant temperature reply (e.g. `41 05 7B` = 83 °C) and show a green / yellow / red zone
- Turn raw fault code bytes into a code (`01 01` = `P0101`) and show a plain-language checklist for a few common codes

## Run it

You need a JDK (Java Development Kit), version 17 or newer. Open a terminal in this folder:

```
javac --release 17 -d out @sources.txt
java -cp out garagelog.Main
```

Run the tests:

```
javac --release 17 -d out @sources.txt test/garagelog/Tests.java
java -cp out garagelog.Tests
```

## Project layout

```
src/garagelog/FuelEntry.java      one fill-up (a record)
src/garagelog/ServiceEntry.java   one service (a record)
src/garagelog/Reminder.java       a due or overdue job (a record)
src/garagelog/GarageLog.java      the calculations (consumption, reminders)
src/garagelog/CsvStorage.java     saving and loading the text file
src/garagelog/Main.java           the text menu
src/garagelog/obd/ObdDecoder.java decoding OBD-II hex replies
src/garagelog/obd/CoolantZone.java the colour zones
src/garagelog/obd/FaultGuide.java  checklists for common fault codes
test/garagelog/Tests.java         55 checks, no libraries needed
```

## Limits (on purpose, for now)

- Consumption is only accurate if you fill the tank completely every time.
- The temperature zones are starting values, not official specs for any car.
- It decodes OBD-II data you type in. It does not talk to an adapter yet.
- The fault guide covers four codes (P0101, P0171, P0300, P0420) and is general guidance, not a diagnosis.

## Next steps

1. Move the tests to JUnit 5 with Maven
2. Store the data in a database (SQLite with JDBC) instead of a text file
3. Read live data from an OBD-II adapter
4. A hybrid battery health view (my Lexus CT200h is the test car)
