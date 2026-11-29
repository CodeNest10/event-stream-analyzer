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
- **Rounding**: decimals to 1 place, half-up. Whole results print without a decimal
  point, so `40` rather than `40.0`. The spec's written rule says exactly that, while its
  example JSON shows `21.0`, `25.0` and `5.0`. I followed the written rule, so those
  values come out of this program as `21`, `25` and `5`.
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

48 tests under `src/test/java`. `mvn test`, or with names shown:

```bash
mvn test -Dsurefire.useFile=false
```

They cover the parser (quoted values, junk tokens, unterminated quotes, bad numbers),
each aggregator including the tie-break and the per-door denial counting, the statistics
in isolation, the JSON writer, the engine's skip counting, argument handling, and
end-to-end runs that check the files on disk, including the empty cases and the exit
codes.

## Design document

`docs/design.pdf` covers the problem statement, the patterns and why, their trade-offs,
the class diagram, and what I'd have to touch to add network logs, JSON Lines input or
CSV output.
`docs/class-diagram.puml` is the diagram source.
