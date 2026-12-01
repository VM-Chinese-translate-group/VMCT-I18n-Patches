"""Prune same-repository PR branches whose current tips have been merged."""

import json
import os
import subprocess


def pages(path):
    data = subprocess.check_output(["gh", "api", "--paginate", "--slurp", path], text=True)
    return [item for page in json.loads(data) for item in page]


def is_ancestor(sha):
    return subprocess.run(
        ["git", "merge-base", "--is-ancestor", sha, "HEAD"],
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    ).returncode == 0


def candidates(branches, pulls, repo, default, preserve_patch_branches):
    active = set()
    merged_heads = set()
    merged_branches = set()
    for pull in pulls:
        if pull["state"] == "open":
            for ref in (pull["head"], pull["base"]):
                if (ref["repo"] or {}).get("full_name") == repo:
                    active.add(ref["ref"])
        head = pull["head"]
        if (pull["merged_at"] and pull["base"]["ref"] == default
                and (head["repo"] or {}).get("full_name") == repo
                and pull["merge_commit_sha"] and is_ancestor(pull["merge_commit_sha"])):
            merged_heads.add(head["sha"])
            merged_branches.add(head["ref"])

    for branch in branches:
        name, tip = branch["name"], branch["commit"]["sha"]
        if branch["protected"] or name in {default, "main", "preview", "stable"} or name in active:
            continue
        # Every root-level branch in the patch repository can be a per-mod publishing branch.
        if preserve_patch_branches and "/" not in name:
            continue
        if name in merged_branches and (tip in merged_heads or is_ancestor(tip)):
            yield name, tip


def main():
    repo = os.environ["GITHUB_REPOSITORY"]
    default = os.environ["DEFAULT_BRANCH"]
    preserve_patch_branches = os.environ["PRESERVE_PATCH_BRANCHES"] == "true"
    branches = pages(f"repos/{repo}/branches?per_page=100")
    pulls = pages(f"repos/{repo}/pulls?state=all&per_page=100")
    for name, tip in candidates(branches, pulls, repo, default, preserve_patch_branches):
        ref = f"refs/heads/{name}"
        # Require the same remote tip so a new push made after inspection survives cleanup.
        subprocess.run([
            "git", "-c", "credential.helper=", "-c", "credential.helper=!gh auth git-credential",
            "push", f"--force-with-lease={ref}:{tip}", "origin", f":{ref}",
        ], check=True)


if __name__ == "__main__":
    main()
