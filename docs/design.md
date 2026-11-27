# Event Stream Analyzer — Design Document

Part I deliverable. The implementation is in `src/main/java/com/codenest/eventstream/`.

---

## 1. Problem statement

A smart building emits a continuous text log in which every line is one event, written as
space-separated `key=value` pairs (values with spaces are quoted). Three different kinds of
event share that one file: **sensor readings** (a measurement under a `sensor` name),
**device events** (a `severity` on a `device`) and **access records** (a badge attempt by a
`user` at a `door`). Nothing on the line names its type — the type has to be inferred from
which keys are present and whether their values are valid. The log is also dirty: lines
arrive corrupted, truncated, with keys missing or with text where a number belongs.

The job is a batch command-line tool that reads such a file, decides for each line which
kind of event it is (or discards it, silently, if it is none of them), accumulates a
different set of statistics for each kind, and writes one pretty-printed JSON file per kind
— including an empty `{}` file for a kind that never appeared, so downstream consumers can
rely on the files existing.

The requirement that shapes the design is not the arithmetic; it is **change**. The record
types will grow (network logs are already anticipated), the input format may become JSON
Lines, and the output may have to be CSV as well as JSON. So the real problem is: compute
these aggregations *and* leave a structure where a new record type, a new input format or a
new output format is an addition rather than an edit. Concretely, the design target is that
adding a record type touches one registry line plus the new classes, and never the engine,
the parser, the writer or any existing record type.

---

## 2. Pattern selection

### 2.1 Chain of Responsibility — classification

**Where:** `core/Aggregator` is a chain link; `core/AnalyzerEngine` is the driver. The
engine builds one aggregator per registered record type and, for each parsed line, offers
the record to each link in turn: `accept(record)` returns `true` when that link recognised
and consumed the record, and the walk stops. A record no link accepts falls off the end of
the chain and is skipped — which is exactly the required "skip malformed lines silently",
with no special case for it.

**Why it fits better than the simpler alternative:** the obvious alternative is a
`classify()` method returning an enum, followed by a `switch` that routes to the right
aggregator. That central `switch` is precisely the giant if/else chain the assignment warns
against: it knows every record type, so every new type edits it, and the classification
rules end up split between the `switch` and the aggregator that owns them. In the chain,
each record type states its own admission rule next to the data it accumulates, and the
engine names no record type at all.

### 2.2 Abstract Factory + Registry — record types

**Where:** `core/RecordTypeModule` exposes `typeName()`, `outputName()` and
`newAggregator()`; the three implementations are `SensorReadingModule`,
`DeviceEventModule`, `AccessRecordModule`. `core/RecordTypeRegistry.withDefaults()` is the
single list of record types, in classification order.

**Why it fits better than the simpler alternative:** `new SensorReadingAggregator()` in
`Main` would be shorter, but then `Main` knows every concrete aggregator *and* the mapping
from record type to output file name, so a new type edits `Main`. With the module as the
factory for its own aggregator, that knowledge lives with the type, and the registry is the
one line that changes. It also makes the engine configurable for tests: a test registry
holds only the modules that test needs, and the chain order is data rather than code.

### 2.3 Template Method — the recognise/consume skeleton

**Where:** `core/AbstractAggregator.accept()` is `final`:

```java
public final boolean accept(ParsedRecord record) {
    if (record == null || !matches(record)) return false;
    consume(record);
    return true;
}
```

Subclasses implement only `matches()` (are the required keys present and valid?) and
`consume()` (fold the record into the accumulators).

**Why it fits better than the simpler alternative:** letting every aggregator implement
`accept()` directly would repeat the same guard three times and invite a subtle bug — an
aggregator that consumes a record it only partly recognises, or that returns `true` without
consuming, silently breaking the chain contract for every type after it. Fixing the
skeleton once makes that class of mistake impossible and leaves subclasses holding only the
two interesting decisions.

### 2.4 Strategy — input and output formats

**Where:** `input/LineParser` (implemented by `KeyValueLineParser`) and
`output/ResultWriter` (implemented by `JsonResultWriter`). Both are chosen in `Main` and
injected; the engine holds a `LineParser` and never parses text itself, and the aggregators
hand back plain nested maps that any writer can render.

**Why it fits better than the simpler alternative:** a static `parseLine()` utility and a
hard-coded `writeJson()` call would work today, but both anticipated changes — JSON Lines
input, CSV output — would then mean editing working code that three record types depend on.
As strategies, each is a new class plus one wiring line, and both are trivially faked in
tests.

---

## 3. Consequences

| Pattern | Benefits | Drawbacks / trade-offs |
| --- | --- | --- |
| **Chain of Responsibility** | No central `switch`; each type owns its own rule next to its state; "skip unknown lines" is the chain's natural fallthrough; types are independently testable | Classification is implicit — to see why a line landed in a type you read the links, not one table. Order matters and is only documented in the registry (a line matching two types goes to the first). Cost is O(types) per line, which is irrelevant at three types but worth noting |
| **Abstract Factory + Registry** | A new record type is one registry line plus its own classes; `Main` names no concrete aggregator; tests build small registries | More classes: each type carries a module alongside its aggregator, which is near-boilerplate for a type that will never vary. One extra indirection from "which types exist" to "what they do" |
| **Template Method** | The chain contract is enforced in one place; subclasses shrink to two methods; a whole class of bug becomes unexpressible | Inheritance couples every aggregator to the base class, and the `final accept()` forecloses an aggregator that would want to consume a record *and* pass it on (e.g. a cross-cutting statistics collector). That would need the base class to change, or the aggregator to skip it |
| **Strategy (parser, writer)** | Format changes are additive; the engine is format-blind; both ends are easy to stub in tests | Two interfaces that have exactly one implementation each today — speculative generality, justified here only because the assignment names both future formats. Aggregator output must stay in a format-neutral shape (nested maps), which is a looser contract than typed result objects |
| **Overall** | Parsing, classification, aggregation and output are separable and separately tested (48 tests); the file is streamed, so memory is bounded by retained values, not file size | ~25 small classes for a task a single 300-line file could do. Reading one record end-to-end means visiting a module, an aggregator, the engine and a writer. For a one-off script this would be over-built; for a tool expected to grow in three named directions it is the point |

A note on what is deliberately *not* a pattern: the statistics live in a plain stateless
utility (`stats/Statistics`, `stats/Numbers`). They have no variation to absorb, so wrapping
them in a strategy would add indirection and buy nothing.

---

## 4. Class diagram

See the rendered diagram on the next page (`class-diagram.svg`); the PlantUML source is
`docs/class-diagram.puml` and can be re-rendered with:

```bash
java -jar plantuml.jar -tsvg docs/class-diagram.puml
```

Pattern roles are labelled in the diagram:

* **Chain of Responsibility** — `AnalyzerEngine` → `Aggregator` links
* **Template Method** — `AbstractAggregator.accept()` (final) → `matches()` / `consume()`
* **Abstract Factory** — `RecordTypeModule.newAggregator()`
* **Registry** — `RecordTypeRegistry`
* **Strategy** — `LineParser` (input format), `ResultWriter` (output format)

Classes marked *«future»* are the extension points discussed in section 5; they are not in
the codebase.

---

## 5. Extensibility

### 5.1 A new record type: Network Logs (`bytes_in`, `bytes_out`, `interface`)

**Add:** `types/network/NetworkLogAggregator extends AbstractAggregator` — `matches()`
requires `interface` plus integer `bytes_in` and `bytes_out`; `consume()` accumulates per
interface; `result()` returns the totals (and `Statistics` already provides whatever
percentiles or averages are wanted). Plus `types/network/NetworkLogModule implements
RecordTypeModule`, returning `outputName() == "network"`.

**Modify:** one line in `RecordTypeRegistry.withDefaults()`:
`.register(new NetworkLogModule())`.

**Untouched:** `AnalyzerEngine`, `Main`, every parser, every writer, every existing record
type. `network.json` appears automatically, including the empty `{}` case, because `Main`
iterates the registry rather than a hard-coded list of three files. Placement in the
registry list is the only decision: it sets chain order, which matters only if a line could
satisfy two types' rules.

### 5.2 A new input format: JSON Lines instead of `key=value`

**Add:** `input/JsonLinesLineParser implements LineParser` — parse each line as a JSON
object and flatten it into the same `Map<String, String>` a `ParsedRecord` wraps, returning
`Optional.empty()` for a line that is not valid JSON (the engine then skips it, exactly as
it skips a corrupted `key=value` line).

**Modify:** the one line in `Main` that constructs the parser — realistically, via a new
`--format` flag added to `CliOptions` that selects between the two, which is the only place
with a decision to make.

**Untouched:** every aggregator, the engine, the registry, the writers. Because `ParsedRecord`
is the format-neutral boundary, no classification or aggregation code can tell the formats
apart. (Nested JSON would need a flattening convention — e.g. `sensor.name` — decided inside
the new parser alone.)

### 5.3 A new output format: CSV in addition to JSON

**Add:** `output/CsvResultWriter implements ResultWriter` with `extension() == "csv"`,
flattening the nested result map into rows (key per record type key, one column per
statistic).

**Modify:** `Main` to write with a list of writers rather than one — a `--output-format`
flag in `CliOptions` (`json`, `csv`, or both), then the existing loop over the registry runs
once per selected writer. Both files are produced side by side; the JSON path is unchanged.

**Untouched:** parsing, classification, aggregation, `JsonWriter`, `JsonResultWriter`. The
aggregators' nested-map result is already format-neutral, which is what makes a second
writer purely additive.
