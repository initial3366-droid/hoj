"""Summarize local judge traces from one copy of each service's logs."""
import argparse
import collections
import json
import math
import re

parser = argparse.ArgumentParser()
parser.add_argument("logs", nargs="+")
parser.add_argument("--fixture", action="store_true")
args = parser.parse_args()
pattern = re.compile(r"judge_trace id=([a-f0-9]{32}) submit=(\d+) stage=(\w+) ms=(-?\d+) outcome=([\w.-]+)")
traces = collections.defaultdict(dict)
duplicates = 0
for path in args.logs:
    with open(path, encoding="utf8", errors="replace") as stream:
        for line in stream:
            if args.fixture and ("private-source-sentinel" in line or "fixture-private" in line):
                raise SystemExit("Sensitive fixture data appeared in logs")
            match = pattern.search(line)
            if not match:
                continue
            trace, submit, stage, ms, outcome = match.groups()
            events = traces[trace, submit]
            if stage in events:
                duplicates += 1
            events[stage] = (int(ms), outcome)

if not traces:
    raise SystemExit("No judge_trace events found")
if args.fixture:
    expected = {"101": ("http", "200"), "102": ("http", "401"),
                "103": ("http", "ResourceAccessException"), "104": ("skip", "cancelled")}
    if len(traces) != 4 or duplicates or {key[1] for key in traces} != set(expected):
        raise SystemExit("Unexpected trace count, IDs or repeated stages")
    for (_, submit), events in traces.items():
        stage, outcome = expected[submit]
        if events[stage][1] != outcome or not {"enqueue", "queue"} <= events.keys():
            raise SystemExit("Incomplete trace for " + submit)
        if submit in ("101", "103") and (events["write"][1] != "0" or events["server"][1] != "ok"):
            raise SystemExit("Missing server result for " + submit)

samples = collections.defaultdict(list)
counts = collections.Counter()
for events in traces.values():
    group = events.get("queue", events.get("persist", (0, "unknown")))[1]
    for stage, (ms, outcome) in events.items():
        label = "/".join((group, stage, outcome))
        counts[label] += 1
        if ms >= 0:
            samples[label].append(ms)
report = {"source": "synthetic-http" if args.fixture else "logs", "traces": len(traces),
          "repeated_stages": duplicates, "stages": {}}
for label, count in sorted(counts.items()):
    values = sorted(samples[label])
    row = {"count": count, "unknown_duration": count - len(values)}
    if values:
        for pct in (50, 95, 99):
            row["p%d_ms" % pct] = values[math.ceil(len(values)*pct/100)-1]
    report["stages"][label] = row
print(json.dumps(report, indent=2))
