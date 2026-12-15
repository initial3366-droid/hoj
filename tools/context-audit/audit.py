"""Reveal scores after scoring and inventory transcript-observed document reads."""
import argparse
import csv
import json
from pathlib import Path
import re
from statistics import median

from run import PLAN


def read_jsonl(path):
    return [json.loads(line) for line in path.read_text().splitlines()]


def command_items(events):
    for event in events:
        if event["type"] == "item.completed":
            item = event.get("item", {})
            if item.get("type") == "command_execution":
                yield item["command"], item["aggregated_output"]


def observed_content(path, text, command, output):
    # rg --files and ls expose names. rg -n and format path:line expose content.
    if re.search(rf"(?:^|\n){re.escape(path)}:(?:\d+:)?[^\n]+", output):
        return True
    if path in command and re.search(r"\b(cat|sed|head|tail|more|less|git show)\b", command):
        contents = {line.strip() for line in text.splitlines() if len(line.strip()) > 25}
        return any(line in output for line in contents)
    return False


def audit(root, scores):
    assignments = json.loads((root / "assignment.json").read_text())
    snapshot = root / "inputs"
    docs = {p.relative_to(snapshot).as_posix(): p.read_text()
            for p in snapshot.rglob("*") if p.is_file()}
    results = []
    catalog = []
    manifests = []
    for key, group in assignments.items():
        run = root / "runs" / key
        entry = scores / key
        if not (entry / "judge.json").exists() or not (run / "status.json").exists():
            continue
        manifest = json.loads((run / "manifest.json").read_text())
        manifests.append({path: digest for path, digest in manifest.items() if path not in docs})
        events = read_jsonl(run / "events.jsonl")
        session = read_jsonl(run / "session.jsonl")
        commands = list(command_items(events))
        visible = [name for name, text in docs.items() if name in manifest and
                   any(observed_content(name, text, c, o) for c, o in commands)]
        for name in list(docs) + ["AGENTS.md"]:
            mode = "absent"
            if name in manifest:
                mode = "observed_content" if name in visible else "no_observed_content"
            if name == "AGENTS.md":
                injected = any(PLAN["fixed_root_text"].strip() in str(row.get("payload", ""))
                               and row.get("type") == "response_item"
                               and row.get("payload", {}).get("role") == "user"
                               for row in session)
                mode = "injected" if injected else "injection_unconfirmed"
            catalog.append([key, group, name, mode])
        browser = json.loads((entry / "browser.json").read_text())
        judge = json.loads((entry / "judge.json").read_text())
        status = json.loads((run / "status.json").read_text())
        checks = browser["checks"]
        usage = next((event["usage"] for event in reversed(events) if event["type"] == "turn.completed"), {})
        results.append({"id": key, "group": group, **status, "checks": checks,
                        "judge": judge, "total": browser["points"] + judge["point"],
                        "observed_docs": visible, "usage": usage,
                        "worker_commands": len(commands)})
    if manifests and not all(manifest == manifests[0] for manifest in manifests):
        raise ValueError("Non-text file manifest differs across replicas")
    if manifests:
        for key, group in assignments.items():
            path = root / "runs" / key / "manifest.json"
            if not path.exists():
                continue
            manifest = json.loads(path.read_text())
            expected_docs = set(docs) if group == "A" else set(PLAN["conditions"][group])
            if set(manifest) & set(docs) != expected_docs:
                raise ValueError(f"Wrong instruction manifest in {key}")
    medians = {}
    for group in PLAN["conditions"]:
        points = [run["total"] for run in results if run["group"] == group]
        if len(points) == PLAN["repeats"]:
            medians[group] = median(points)
    decision = None
    if len(medians) == 3:
        decision = "C"
        for group in ("B", "A"):
            if medians[group] - medians[decision] >= 2:
                decision = group
    with (root / "reads.tsv").open("w", newline="") as stream:
        out = csv.writer(stream, delimiter="\t")
        out.writerow(["匿名编号", "组", "路径", "对话记录证据"])
        out.writerows(catalog)
    report = {"replicas": results, "medians": medians, "provisional_decision": decision,
              "requires_manual_leak_review": True}
    (root / "scorecard.json").write_text(json.dumps(report, indent=2, ensure_ascii=False))
    print(json.dumps({"count": len(results), "medians": medians, "winner_pending_leak_review": decision}))


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("experiment", type=Path)
    parser.add_argument("scores", type=Path)
    args = parser.parse_args()
    audit(args.experiment, args.scores)
