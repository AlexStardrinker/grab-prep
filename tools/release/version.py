"""App version tool. version.properties is the single source of truth (see docs/versioning.md).

  python tools/release/version.py show            print the version name and Android versionCode
  python tools/release/version.py check           fail unless version.properties and CHANGELOG.md agree
  python tools/release/version.py bump patch|minor|major
                                                  raise the version and turn "Unreleased" into a release
  python tools/release/version.py notes [X.Y.Z]   print one version's changelog text (release notes)

versionCode = 1,000,000 + MAJOR*10,000 + MINOR*100 + PATCH. The same formula is in app/build.gradle.kts.
"""
import datetime
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
PROPS = ROOT / "version.properties"
CHANGELOG = ROOT / "CHANGELOG.md"
VERSION_RE = re.compile(r"^(\d{1,2})\.(\d{1,2})\.(\d{1,2})$")
UNRELEASED = "## [Unreleased]"


def read_version(props: pathlib.Path = PROPS) -> str:
    m = re.search(r"^VERSION_NAME=(\S+)$", props.read_text(encoding="utf-8"), re.MULTILINE)
    if not m or not VERSION_RE.match(m.group(1)):
        raise SystemExit("version.properties needs a line VERSION_NAME=MAJOR.MINOR.PATCH (each part 0-99)")
    return m.group(1)


def version_code(name: str) -> int:
    major, minor, patch = (int(x) for x in VERSION_RE.match(name).groups())
    return 1_000_000 + major * 10_000 + minor * 100 + patch


def next_version(name: str, part: str) -> str:
    major, minor, patch = (int(x) for x in VERSION_RE.match(name).groups())
    if part == "major":
        major, minor, patch = major + 1, 0, 0
    elif part == "minor":
        minor, patch = minor + 1, 0
    elif part == "patch":
        patch += 1
    else:
        raise SystemExit("bump needs patch, minor or major")
    if max(major, minor, patch) > 99:
        raise SystemExit("version parts only go up to 99 (the versionCode formula needs that)")
    return f"{major}.{minor}.{patch}"


def section(text: str, name: str):
    """The body of '## [name]' (up to the next '## ' heading), or None."""
    m = re.search(rf"^## \[{re.escape(name)}\][^\n]*\n(.*?)(?=^## |\Z)", text, re.MULTILINE | re.DOTALL)
    return m.group(1).strip() if m else None


def release_changelog(text: str, new: str, today: str) -> str:
    body = section(text, "Unreleased")
    if body is None:
        raise SystemExit("CHANGELOG.md has no '## [Unreleased]' section")
    if not body:
        raise SystemExit("Nothing under '## [Unreleased]' in CHANGELOG.md: write what changed first")
    return text.replace(UNRELEASED, f"{UNRELEASED}\n\n## [{new}] - {today}", 1)


def check() -> int:
    name = read_version()
    text = CHANGELOG.read_text(encoding="utf-8")
    if section(text, name) is None:
        print(f"FAIL: CHANGELOG.md has no '## [{name}]' section for the version in version.properties")
        return 1
    if section(text, "Unreleased") is None:
        print("FAIL: CHANGELOG.md has no '## [Unreleased]' section")
        return 1
    print(f"ok: version {name} (versionCode {version_code(name)}) has a changelog entry")
    return 0


def main(argv) -> int:
    cmd = argv[1] if len(argv) > 1 else "show"
    if cmd == "show":
        name = read_version()
        print(f"{name} (versionCode {version_code(name)})")
        return 0
    if cmd == "check":
        return check()
    if cmd == "notes":
        name = argv[2].lstrip("v") if len(argv) > 2 else read_version()
        body = section(CHANGELOG.read_text(encoding="utf-8"), name)
        if body is None:
            print(f"No changelog section for {name}", file=sys.stderr)
            return 1
        print(body)
        return 0
    if cmd == "bump":
        old = read_version()
        new = next_version(old, argv[2] if len(argv) > 2 else "")
        changelog = release_changelog(CHANGELOG.read_text(encoding="utf-8"), new, datetime.date.today().isoformat())
        CHANGELOG.write_text(changelog, encoding="utf-8", newline="\n")
        PROPS.write_text(re.sub(r"(?m)^VERSION_NAME=.*$", f"VERSION_NAME={new}", PROPS.read_text(encoding="utf-8")),
                         encoding="utf-8", newline="\n")
        print(f"{old} -> {new} (versionCode {version_code(new)})")
        print(f"Next: commit, open a PR, merge it, then tag the merge commit: git tag v{new} <sha> && git push origin v{new}")
        return 0
    print(__doc__)
    return 2


if __name__ == "__main__":
    sys.exit(main(sys.argv))
