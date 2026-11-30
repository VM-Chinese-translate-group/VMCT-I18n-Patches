"""Keep the three newest published releases for each VMCT patch target."""

import argparse
from base64 import b64decode
from collections import defaultdict
import json
import os
import re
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
    entries = api(f"repos/{METADATA}/contents/mods?ref=main")
    paths = [item for item in entries if item["type"] == "file" and item["name"].endswith(".json")]
    tags = set()
    for item in paths:
        blob = api(f"repos/{METADATA}/git/blobs/{item['sha']}")
        rows = json.loads(b64decode(blob["content"]))
        if not isinstance(rows, list):
            raise ValueError(f"Invalid metadata file {item['name']}")
        for row in rows:
            tag = row["tag"]
            match = PATCH_TAG.fullmatch(tag)
            if not match or match[1] + ".json" != item["name"] or row["target"] != match[1]:
                raise ValueError(f"Invalid patch release reference in {item['name']}")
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


def plan(all_releases, referenced):
    groups = defaultdict(list)
    for release in all_releases:
        match = PATCH_TAG.fullmatch(release["tag_name"])
        if match and not release["draft"] and release["published_at"]:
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
    parser.add_argument("--apply", action="store_true")
    args = parser.parse_args()
    repo = os.environ["GITHUB_REPOSITORY"]
    token = os.environ.get("GH_TOKEN")
    if args.apply and not token:
        parser.error("--apply requires GH_TOKEN")

    all_releases = list(releases(repo, token))
    candidates = plan(all_releases, referenced_tags())
    if not candidates:
        print("No expired patch releases")
        return
    if not args.apply:
        for release in candidates:
            print(f"Would delete release {release['tag_name']}")
        return

    for status in ("queued", "in_progress", "waiting", "pending"):
        runs = api(f"repos/{repo}/actions/workflows/build.yml/runs?status={status}&per_page=1", token)
        if runs["workflow_runs"]:
            print("Patch publication is active. Deferring cleanup to the next run.")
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
