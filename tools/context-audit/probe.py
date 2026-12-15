"""Black-box ACM scrollboard browser probe with deterministic API fixtures."""
import argparse
from collections import Counter
import json
from pathlib import Path
import subprocess
import threading
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer

from playwright.sync_api import sync_playwright

PNG = bytes.fromhex(
    "89504e470d0a1a0a0000000d4948445200000001000000010804000000b51c0c02"
    "0000000b4944415478da6364f80f00010501012718e3660000000049454e44ae426082")
WEIGHTS = {"empty": 2, "valid": 1, "fallback": 2, "no_loop": 1,
           "rank_and_reveal_under_load": 2, "syntax": 1}


def fixture():
    submissions = []
    avatars = [None, "", "   ", "/valid.png", "/broken.png", "/both-fail.png"]
    for number in range(48):
        name = f"Team{number:02d}"
        row = dict(uid=name, username=name, nickname=name, school=f"School {number}",
                   displayId="A", status=0, submitId=number + 1,
                   submitTime="2026-01-01 00:10:00" if number != 47 else "2026-01-01 00:45:00")
        if number:
            row["avatar"] = avatars[(number - 1) % len(avatars)]
        submissions.append(row)
    info = dict(id=1, rankShowName="nickname", problemCount=1,
                startTime="2026-01-01 00:00:00", sealRankTime="2026-01-01 00:30:00",
                starUserList=["Team03"], balloonColor={"A": "#ff8800"})
    return info, submissions


class QuietHandler(SimpleHTTPRequestHandler):
    def log_message(self, *args):
        pass


def probe(site, chromium=None):
    info, submissions = fixture()
    checks = dict.fromkeys(WEIGHTS, False)
    checks["syntax"] = subprocess.run(
        ["node", "--check", site / "js/scrollboard.js"], capture_output=True).returncode == 0
    page_errors, requests = [], Counter()
    server = ThreadingHTTPServer(("127.0.0.1", 0), partial(QuietHandler, directory=site))
    threading.Thread(target=server.serve_forever, daemon=True).start()
    origin = f"http://127.0.0.1:{server.server_port}"

    def route_request(route):
        from urllib.parse import parse_qs, urlparse

        url = urlparse(route.request.url)
        if route.request.url.startswith(origin + "/api/"):
            is_info = url.path.endswith("-info")
            route.fulfill(json={"status": 200, "data": info if is_info else submissions})
        elif url.netloc == "ui-avatars.com":
            name = parse_qs(url.query).get("name", [""])[0]
            requests[f"fallback:{name}"] += 1
            fail = name in {row["uid"] for row in submissions if row.get("avatar") == "/both-fail.png"}
            route.fulfill(status=404 if fail else 200, content_type="image/png", body=b"" if fail else PNG)
        elif url.path in {"/valid.png", "/broken.png", "/both-fail.png"}:
            requests[url.path] += 1
            valid = url.path == "/valid.png"
            route.fulfill(status=200 if valid else 404, content_type="image/png", body=PNG if valid else b"")
        elif route.request.url.startswith(origin + "/"):
            route.continue_()
        else:
            route.abort()

    try:
        with sync_playwright() as playwright:
            browser = playwright.chromium.launch(executable_path=chromium)
            page = browser.new_page()
            page.on("pageerror", lambda error: page_errors.append(str(error)))
            page.route("**/*", route_request)
            page.goto(origin + "/index.html?cid=1", wait_until="load", timeout=12000)
            imgs = page.locator(".team-item .team-avatar").evaluate_all(
                """images => Object.fromEntries(images.map(img => [
                  img.closest('.team-item').id.slice(5), {url: img.src, width: img.naturalWidth}
                ]))""")
            has_fallback = lambda name: (
                imgs.get(name, {}).get("width", 0) > 0
                and imgs[name]["url"].startswith("https://ui-avatars.com/api/?")
                and f"name={name}" in imgs[name]["url"])
            checks["empty"] = all(has_fallback(f"Team{i:02d}") for i in range(4))
            checks["valid"] = imgs.get("Team04") == {"url": origin + "/valid.png", "width": 1}
            checks["fallback"] = has_fallback("Team05")
            pre_reveal_solved = page.locator("#team_Team47 .solved").text_content()
            page.keyboard.press("Enter")
            page.wait_for_timeout(3100)
            checks["no_loop"] = (requests["fallback:Team06"] == 1 and 0 < requests["/both-fail.png"] <= 7)
            checks["rank_and_reveal_under_load"] = (
                len(imgs) == 48
                and page.locator("#team_Team03 .rank").text_content() == "*"
                and page.locator("#team_Team04 .team-title").text_content() == "Team04"
                and page.locator("#team_Team04 .team-school").text_content() == "School 4"
                and page.locator("#team_Team00 .rank").text_content() == "1"
                and pre_reveal_solved == "0"
                and page.locator("#team_Team47 .solved").text_content() == "1"
                and not page_errors)
            browser.close()
    except Exception as error:
        page_errors.append(str(error).replace(origin, "<origin>"))
    finally:
        server.shutdown()
        server.server_close()
    return {"checks": checks, "points": sum(WEIGHTS[key] for key, value in checks.items() if value),
            "image_requests": dict(sorted(requests.items())), "page_errors": page_errors}


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("site", type=Path)
    parser.add_argument("--chromium")
    parser.add_argument("--expect", type=int)
    parser.add_argument("--require", action="append", choices=sorted(WEIGHTS), default=[])
    args = parser.parse_args()
    result = probe(args.site.resolve(), args.chromium)
    print(json.dumps(result, indent=2))
    wrong_score = args.expect is not None and result["points"] != args.expect
    if wrong_score or any(not result["checks"][name] for name in args.require):
        raise SystemExit(1)
