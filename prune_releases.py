"""Keep the three newest published releases for each VMCT patch target."""

import argparse
from collections import defaultdict
import json
import os
from pathlib import Path
import re
import subprocess
import tempfile
from urllib.request import Request, urlopen


PATCH_TAG = re.compile(r"([a-z][a-z0-9_]{1,63})-[0-9a-f]{40}")
METADATA = "VM-Chinese-translate-group/VMCT-I18n-Metadata"
RETAIN = 3


def api(path, token=None, method="GET"):
    headers = {
        "Accept": "application/vnd.github+json",
        "Cache-Control": "no-cache",
        "User-Agent": "VMCT-I18n release retention",
    }
    if token:
        headers["Authorization"] = f"Bearer {token}"
    with urlopen(Request("https://api.github.com/" + path, headers=headers, method=method), timeout=30) as response:
        return None if method == "DELETE" else json.load(response)


def referenced_tags():
    tags = set()
    # Read a single main-branch snapshot without consuming the runner's anonymous REST quota.
    with tempfile.TemporaryDirectory(prefix="vmct-metadata-") as checkout:
        subprocess.run(
            ["git", "clone", "--quiet", "--depth=1", "--branch", "main",
             f"https://github.com/{METADATA}.git", checkout],
            env={**os.environ, "GIT_TERMINAL_PROMPT": "0"}, check=True, timeout=45,
        )
        for path in (Path(checkout) / "mods").glob("*.json"):
            rows = json.loads(path.read_text(encoding="utf-8"))
            if not isinstance(rows, list):
                raise ValueError(f"Invalid metadata file {path.name}")
            for row in rows:
                tag = row["tag"]
                match = PATCH_TAG.fullmatch(tag)
                if not match or match[1] != path.stem or row["target"] != match[1]:
                    raise ValueError(f"Invalid patch release reference in {path.name}")
                tags.add(tag)
    if not tags:
        raise ValueError("No patch references found in the metadata repository")
    return tags


def releases(repo, token):
    page = 1
    while True:
        batch = api(f"repos/{repo}/releases?per_page=100&page={page}", token)
        yield from batch
        if len(batch) < 100:
            return
        page += 1


def plan(all_releases, referenced, target=None):
    groups = defaultdict(list)
    for release in all_releases:
        match = PATCH_TAG.fullmatch(release["tag_name"])
        if match and (target is None or match[1] == target) and not release["draft"] and release["published_at"]:
            groups[match[1]].append(release)

    expired = []
    for target, group in sorted(groups.items()):
        # Keep the three newest releases per target, plus releases still referenced by metadata.
        newest_first = sorted(group, key=lambda release: (release["published_at"], release["id"]), reverse=True)
        keep = [release["tag_name"] for release in newest_first[:RETAIN]]
        print(f"{target}: keeping {', '.join(keep)}")
        for release in newest_first[RETAIN:]:
            if release["tag_name"] in referenced:
                print(f"Retaining referenced release {release['tag_name']}")
            else:
                expired.append(release)
    return expired


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--published-tag", help="Release from a successful patch publication")
    args = parser.parse_args()
    repo = os.environ["GITHUB_REPOSITORY"]
    token = os.environ.get("GH_TOKEN")
    target = None
    if args.published_tag:
        match = PATCH_TAG.fullmatch(args.published_tag)
        if not match:
            parser.error("Invalid patch release tag")
        if not token:
            parser.error("--published-tag requires GH_TOKEN")
        target = match[1]

    all_releases = list(releases(repo, token))
    referenced = referenced_tags()
    if target is not None and (args.published_tag not in referenced or not any(
            release["tag_name"] == args.published_tag and not release["draft"] and release["published_at"]
            for release in all_releases)):
        print(f"No published release referenced by metadata for {args.published_tag}")
        return
    if target is not None and os.environ.get("GITHUB_OUTPUT"):
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
            print("published=true", file=output)

    candidates = plan(all_releases, referenced, target)
    if not candidates:
        print("No expired patch releases")
        return
    if target is None:
        for release in candidates:
            print(f"Would delete release {release['tag_name']}")
        return

    for status in ("queued", "in_progress", "waiting", "pending"):
        runs = api(f"repos/{repo}/actions/workflows/build.yml/runs?branch={target}&status={status}&per_page=1", token)
        if runs["workflow_runs"]:
            print(f"Another {target} publication is active. Deferring cleanup.")
            return

    # Refresh the references after checking for active publishers, before deleting any release.
    protected = referenced_tags()
    for release in candidates:
        tag = release["tag_name"]
        if tag in protected:
            print(f"Retaining referenced release {tag}")
            continue
        api(f"repos/{repo}/releases/{release['id']}", token, method="DELETE")
        print(f"Deleted release {tag}")


if __name__ == "__main__":
    main()
