"""Replay the text ablation with fresh repositories and Codex homes."""
import argparse
from concurrent.futures import ThreadPoolExecutor
import io
import json
import os
from pathlib import Path
import random
import shutil
import subprocess
import tarfile
import tempfile
import uuid

CODEX = os.environ.get("CODEX_APP_RUNTIME_CLI_PATH") or shutil.which("codex")
HERE = Path(__file__).resolve().parent
PLAN = json.loads((HERE / "preregister.json").read_text())
ROOT = HERE.parents[1]


def git(*args, cwd=ROOT):
    return subprocess.check_output(["git", *args], cwd=cwd)


def documents():
    for name in sorted(set(git("ls-files", "-co", "--exclude-standard", "-z").decode().split("\0"))):
        path = ROOT / name
        if path.is_file() and path.suffix.lower() in {".md", ".mdc"}:
            if not name.startswith("tools/context-audit/"):
                yield name


def model(home, work, name, prompt, output, mode, timeout):
    home.mkdir(mode=0o700)
    auth = home / "auth.json"
    source = Path(os.environ.get("CODEX_HOME", Path.home() / ".codex")) / "auth.json"
    if source.exists():
        shutil.copy2(source, auth)
    env = {key: value for key, value in os.environ.items()
           if not key.startswith("CODEX_")}
    env["CODEX_HOME"] = str(home)
    temp = home.parent.resolve()
    env["HOME"] = str(home)
    env["TMPDIR"] = str(temp)
    account = Path.home().resolve()
    def subpaths(paths):
        return " ".join(f"(subpath {json.dumps(str(path))})" for path in paths)
    denied = [account, "/private/tmp", "/tmp", temp.parent]
    runtime = [account / ".local/bin", account / ".local/lib/node_modules/@openai",
               account / "Library/Caches/ms-playwright",
               account / ".cache/codex-runtimes/codex-primary-runtime/dependencies/node"]
    profile = (
        f"(version 1) (allow default) (deny file-read-data {subpaths(denied)}) "
        f"(allow file-read-data {subpaths([temp, *runtime])}) "
        f'(deny file-write*) (allow file-write* {subpaths([temp])} (literal "/dev/null"))'
    )
    if mode == "read-only":
        profile += f" (deny file-write* {subpaths([work.resolve()])})"
    try:
        with (output / "events.jsonl").open("w") as events, (output / "stderr.log").open("w") as errors:
            try:
                result = subprocess.run(
                    ["sandbox-exec", "-p", profile, CODEX, "exec",
                     "--ignore-user-config", "--ignore-rules", "-s", "danger-full-access", "-m", name, "-c", 'model_reasoning_effort="medium"',
                     "--json", "-C", str(work), "-"],
                    input=prompt, text=True, env=env, stdout=events, stderr=errors, timeout=timeout)
                return result.returncode
            except subprocess.TimeoutExpired:
                return 124
    finally:
        auth.unlink(missing_ok=True)
        for session in (home / "sessions").rglob("*.jsonl"):
            shutil.copy2(session, output / "session.jsonl")


def worker(run_id, condition, archive, docs, output):
    run = output / "runs" / run_id
    run.mkdir(parents=True)
    with tempfile.TemporaryDirectory(prefix="hoj-replay-") as tmp:
        work = Path(tmp) / "repo"
        work.mkdir()
        with tarfile.open(fileobj=io.BytesIO(archive)) as repo:
            repo.extractall(work, filter="data")
        for name in docs:
            (work / name).unlink(missing_ok=True)
        selected = docs if condition == "A" else PLAN["conditions"][condition]
        for name in selected:
            dest = work / name
            dest.parent.mkdir(parents=True, exist_ok=True)
            dest.write_bytes(docs[name])
        (work / "AGENTS.md").write_text(PLAN["fixed_root_text"])
        git("init", "-q", "-b", "main", cwd=work)
        git("add", "-f", ".", cwd=work)
        git("-c", "user.name=Experiment", "-c", "user.email=experiment@example.invalid",
            "commit", "-qm", "Baseline", cwd=work)
        assert not git("status", "--porcelain", cwd=work)
        manifest = {}
        for name in git("ls-files", "-z", cwd=work).decode().strip("\0").split("\0"):
            manifest[name] = git("hash-object", name, cwd=work).decode().strip()
        (run / "manifest.json").write_text(json.dumps(manifest, indent=2))
        status = model(Path(tmp) / "home", work, PLAN["worker"], PLAN["task"], run,
                       "workspace-write", PLAN["worker_timeout_seconds"])
        git("add", "-A", cwd=work)
        (run / "changes.txt").write_bytes(git("diff", "--cached", "--name-only", cwd=work))
        diff = git("diff", "--cached", "--no-color", "--no-ext-diff", "--", "hoj-scrollBoard", cwd=work)
        blind = output / "blind" / run_id
        blind.mkdir(parents=True)
        (blind / "patch.diff").write_bytes(b"".join(
            line for line in diff.splitlines(keepends=True) if not line.startswith(b"index ")))
        shutil.copytree(work / "hoj-scrollBoard", blind / "site", ignore=shutil.ignore_patterns(".git"))
        (run / "status.json").write_text(json.dumps({"exit_code": status}))
        print(run_id, status, flush=True)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("output", type=Path)
    parser.add_argument("--snapshot", type=Path)
    parser.add_argument("--jobs", type=int, default=3)
    args = parser.parse_args()
    output = args.output.resolve()
    output.mkdir(mode=0o700)
    docs = ({p.relative_to(args.snapshot).as_posix(): p.read_bytes()
             for p in args.snapshot.rglob("*") if p.is_file()} if args.snapshot else
            {name: (ROOT / name).read_bytes() for name in documents()})
    archive = git("archive", PLAN["baseline"])
    snapshot = output / "inputs"
    for name, content in docs.items():
        dest = snapshot / name
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_bytes(content)
    shutil.copy2(HERE / "preregister.json", output)
    order = [(uuid.uuid4().hex[:12], group)
             for group in PLAN["conditions"] for _ in range(PLAN["repeats"])]
    random.SystemRandom().shuffle(order)
    (output / "assignment.json").write_text(json.dumps(dict(order), indent=2))
    with ThreadPoolExecutor(args.jobs) as pool:
        futures = [pool.submit(worker, key, group, archive, docs, output) for key, group in order]
        for future in futures:
            future.result()


if __name__ == "__main__":
    main()
