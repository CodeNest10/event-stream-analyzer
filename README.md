# Event Stream Analyzer

Reads a text log of smart-building events, works out what each line is, and writes the
aggregated numbers out as JSON, one file per kind of record.

Java 17, Maven, JUnit 5. No third-party libraries: the JSON output is written by
`output/JsonWriter.java`, which is about a hundred lines and only has to handle the
shapes this program produces.

## Build and run

```bash
mvn clean package
java -jar target/analyzer.jar --file samples/events.txt --outdir results/
```

`--file` is required. `--outdir` defaults to the current directory and is created if it
doesn't exist. Missing arguments or an unreadable file exit with code 2; an I/O failure
exits with 3. Bad *data* lines are not errors; they're skipped and the run continues.

A one-line summary of how many lines were read, classified and skipped goes to stderr, so
stdout stays empty and no individual bad line is ever reported.

Without Maven:

```bash
javac --release 17 -d out $(find src/main -name '*.java')
java -cp out com.codenest.eventstream.Main --file samples/events.txt --outdir results/
```

## Input

Every line is space-separated `key=value` pairs, with quotes around values that contain
spaces (`msg="Heartbeat OK"`). Lines start with `ts`, which I parse but never use. Extra
keys are ignored.

A line is classified by which keys it has, checked in this order:

1. `sensor` + a numeric `reading` → sensor reading
2. `device` + `severity` of CRITICAL/ERROR/WARN/INFO → device event
3. `user` + `door` + `result` (GRANTED/DENIED) + integer `duration_ms` → access record

Numbers have to be written plainly: `reading` matches `-?\d+(\.\d+)?` and `duration_ms`
matches `-?\d+`. `Double.parseDouble` would otherwise accept `5f`, `0x1p3`, `1e5` and
`+5`, none of which belong in this log, so those lines count as malformed.

Anything else (corrupted text, a missing key, `reading=abc`) is skipped without a
message, which is what the spec asks for.

## Output

`sensors.json`, `devices.json` and `access.json`, pretty-printed with 2-space indents.
All three are always written; a type with no records gets `{}`.

How the numbers are worked out, so you can reproduce them:

- **Median**: middle value, or the average of the middle two when the count is even.
- **Percentiles**: nearest rank. For N sorted values the p-th percentile sits at index
  `ceil(p/100 * N) - 1`. For `[10, 20]` that makes the 50th percentile 10 while the median
  is 15. The two methods genuinely disagree and that's intended.
- **Standard deviation**: population (divide by N).
- **Rounding**: everything is rounded half-up to 1 decimal place. Whether the decimal
  point is then kept depends on how the readings were written, which is the rule that fits
  every value in the spec's example JSON:
  - `minimum`, `median`, `average` and `maximum` print without a decimal point only when
    every reading for that sensor arrived as a whole number, with no `.` and no exponent.
    So `humidity_percent` read as `40` and `50` gives `40`, `45`, `45`, `50`, while
    `temperature_celsius` read with `18.5` and `25.0` gives `21.0` and `25.0`.
  - A whole-number sensor whose average works out fractional still shows it: readings
    `10` and `15` give an average of `12.5`.
  - `std_dev` always keeps its decimal place, so `5.0` and `0.0`, never `5` or `0`.
  - Counts, and the `duration_ms` figures in `access.json`, are integers throughout.
- **Severity ties**: when a device has two severities with the same count, the higher one
  wins: CRITICAL > ERROR > WARN > INFO.
- **`by_severity`** only lists levels that actually occurred.
- **`flagged_users`**: anyone with 3+ denials *at that door*. Denials don't add up across
  doors.

Sensor names and door names are whatever shows up in the data; nothing is hard-coded.

## How it's put together

```
Main                  reads args, wires everything up
cli/                  argument parsing and validation
input/                LineParser + the key=value implementation, ParsedRecord
core/                 the engine, the aggregator interface and base class, the registry
stats/                median, population std dev, nearest-rank percentile, rounding
output/               ResultWriter + the JSON implementation
types/{sensor,device,access}/   one package per record type
```

The engine reads a line, hands it to the parser, then offers the result to each
aggregator in turn until one accepts it. Each aggregator decides for itself whether a
record is its business, so there's no central switch listing the record types, and a line
nobody claims just falls through and gets skipped.

Adding a record type means writing an aggregator, writing a module for it, and adding one
line to `RecordTypeRegistry`. Nothing existing changes, and the new JSON file appears on
its own because `Main` loops over the registry instead of a fixed list of three files.

The file is read a line at a time rather than slurped, so a large log doesn't blow up
memory, just whatever the aggregators hold on to.

## Tests

60 tests under `src/test/java`. `mvn test`, or with names shown:

```bash
mvn test -Dsurefire.useFile=false
```

They cover the parser (quoted values, junk tokens, unterminated quotes, bad numbers,
and values like `5f` or `0x10` that Java would parse but this format does not allow), each
aggregator including the tie-break and the per-door denial counting, the number formatting
rules above, the statistics in isolation, the JSON writer, the engine's skip counting,
argument handling, and end-to-end runs that check the files on disk, including the empty
cases and the exit codes.

## Design document

`docs/design.pdf` covers the problem statement, the patterns and why, their trade-offs,
the class diagram, and what I'd have to touch to add network logs, JSON Lines input or
CSV output.
`docs/class-diagram.puml` is the diagram source.
