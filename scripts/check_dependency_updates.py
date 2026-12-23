#!/usr/bin/env python3
"""Print NO_UPDATES, or UPDATES plus one line per newer pin. Stderr is not for the chat."""
import json, re, urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
UA = {"User-Agent": "braincup-dep-check"}
def get(url, timeout=30):
    req = urllib.request.Request(url, headers=UA)
    with urllib.request.urlopen(req, timeout=timeout) as r:
        return r.read()

def split_ver(v):
    main, _, pre = v.partition("-")
    nums = tuple(int(p) if p.isdigit() else p for p in main.split(".") if p)
    return nums, (pre or None)

def ver_key(v):
    nums, pre = split_ver(v)
    if pre is None:
        pre_key = (1,)
    else:
        parts = tuple((0, int(t)) if t.isdigit() else (0, t.lower()) for t in re.split(r"[.\-]", pre) if t)
        pre_key = (0, parts)
    return (nums, pre_key)

def newer(current, versions):
    """A final release does not move to a suffixed build (compat, alpha, rc)."""
    _, cur_pre = split_ver(current)
    best = None
    for v in versions:
        _, pre = split_ver(v)
        if cur_pre is None and pre is not None:
            continue
        if ver_key(v) > ver_key(current) and (best is None or ver_key(v) > ver_key(best)):
            best = v
    return best

def meta_versions(group, artifact):
    g = group.replace(".", "/")
    urls = [
        f"https://repo1.maven.org/maven2/{g}/{artifact}/maven-metadata.xml",
        f"https://dl.google.com/dl/android/maven2/{g}/{artifact}/maven-metadata.xml",
        f"https://plugins.gradle.org/m2/{g}/{artifact}/maven-metadata.xml",
    ]
    for url in urls:
        try:
            text = get(url).decode("utf-8", "replace")
        except Exception:
            continue
        return re.findall(r"<version>([^<]+)</version>", text)
    return None

def section(text, name):
    m = re.search(rf"\[{name}\](.*?)(?:\n\[|\Z)", text, re.S)
    return m.group(1) if m else ""

def main():
    updates = []
    failed = []
    cat = (ROOT / "gradle/libs.versions.toml").read_text()
    versions = dict(re.findall(r'(?m)^([A-Za-z0-9._-]+)\s*=\s*"([^"]+)"', section(cat, "versions")))
    reps = {}
    for mod, ref in re.findall(r'module\s*=\s*"([^"]+)"\s*,\s*version\.ref\s*=\s*"([^"]+)"', cat):
        reps.setdefault(ref, ("lib", mod))
    for pid, ref in re.findall(r'id\s*=\s*"([^"]+)"\s*,\s*version\.ref\s*=\s*"([^"]+)"', cat):
        reps.setdefault(ref, ("plugin", pid))
    skip = {"appVersion", "android-versionCode", "android-compileSdk", "android-minSdk", "android-targetSdk"}
    for ref, cur in versions.items():
        if ref in skip or ref not in reps:
            continue
        kind, coord = reps[ref]
        if kind == "lib":
            group, artifact = coord.split(":", 1)
        else:
            group, artifact = coord, coord + ".gradle.plugin"
        found = meta_versions(group, artifact)
        if found is None:
            failed.append(ref)
            continue
        nxt = newer(cur, found)
        if nxt:
            updates.append(f"{ref} {cur} -> {nxt}")

    for cur in sorted(set(re.findall(r'ktlint\("([^"]+)"\)', (ROOT / "composeApp/build.gradle.kts").read_text()))):
        found = meta_versions("com.pinterest.ktlint", "ktlint-cli")
        if found is None:
            failed.append("ktlint")
        else:
            nxt = newer(cur, found)
            if nxt:
                updates.append(f"ktlint {cur} -> {nxt}")

    wrapper = (ROOT / "gradle/wrapper/gradle-wrapper.properties").read_text()
    cur = re.search(r"gradle-(\d[^-\s]+)-bin\.zip", wrapper).group(1)
    try:
        latest = json.loads(get("https://services.gradle.org/versions/current"))["version"]
        nxt = newer(cur, [latest])
        if nxt:
            updates.append(f"gradle {cur} -> {nxt}")
    except Exception:
        failed.append("gradle")

    lock = (ROOT / "Gemfile.lock").read_text()
    cur = re.search(r"(?m)^    fastlane \(([^)]+)\)", lock).group(1)
    try:
        latest = json.loads(get("https://rubygems.org/api/v1/versions/fastlane/latest.json"))["version"]
        nxt = newer(cur, [latest])
        if nxt:
            updates.append(f"fastlane {cur} -> {nxt}")
    except Exception:
        failed.append("fastlane")

    # .ruby-version is "3.4", which already floats on the 3.4 line. Only an exact
    # x.y.z pin can be behind a patch. A Ruby major is not an automatic edit.
    ruby = (ROOT / ".ruby-version").read_text().strip()
    if re.fullmatch(r"\d+\.\d+\.\d+", ruby):
        try:
            cycles = json.loads(get("https://endoflife.date/api/ruby.json"))
            cycle = ".".join(ruby.split(".")[:2])
            match = next((c for c in cycles if str(c.get("cycle")) == cycle), None)
            latest = (match or {}).get("latest")
            if latest and newer(ruby, [latest]):
                updates.append(f"ruby {ruby} -> {latest}")
        except Exception:
            failed.append("ruby")

    compile_sdk = versions.get("android-compileSdk", "")
    minors = []
    for p in ROOT.glob("*/*.kts"):
        minors += [int(n) for n in re.findall(r"(?:compileSdkMinor|minorApiLevel)\s*=\s*(\d+)", p.read_text())]
    minor = str(min(minors)) if minors else "0"
    current_sdk = compile_sdk if minor in ("", "0") else f"{compile_sdk}.{minor}"
    try:
        xml = get("https://dl.google.com/android/repository/repository2-4.xml", timeout=60).decode("utf-8", "replace")
        plats = re.findall(r'path="platforms;android-(\d+(?:\.\d+)?)"', xml)
        stables = [p for p in plats if "beta" not in p]
        nxt = newer(current_sdk, stables)
        if nxt:
            updates.append(f"android-compileSdk {current_sdk} -> {nxt}")
    except Exception:
        failed.append("android-sdk")

    seen = set()
    for path in (ROOT / ".github/workflows").glob("*.yml"):
        for spec, ref in re.findall(r"uses:\s*([^@\s]+)@([^\s#]+)", path.read_text()):
            parts = spec.split("/")
            if len(parts) < 2 or not re.match(r"v\d", ref):
                continue
            owner_repo = "/".join(parts[:2])
            if (owner_repo, ref) in seen:
                continue
            seen.add((owner_repo, ref))
            # Workflows pin floating majors (checkout@v7). Those already pick up
            # patch releases. Only a newer major needs a file edit.
            # gradle/actions v6 accepts gradle.com terms, so never leave the v5 line.
            try:
                rel = json.loads(get(f"https://api.github.com/repos/{owner_repo}/releases/latest"))
                tag = rel.get("tag_name", "")
            except Exception:
                failed.append(owner_repo)
                continue
            cur_m = re.fullmatch(r"v(\d+)", ref)
            new_m = re.fullmatch(r"v(\d+)(?:\.\d+)*", tag)
            if not cur_m or not new_m:
                continue
            if int(new_m.group(1)) <= int(cur_m.group(1)):
                continue
            if owner_repo.startswith("gradle/actions") and int(new_m.group(1)) >= 6:
                continue
            updates.append(f"action {owner_repo} {ref} -> v{new_m.group(1)}")

    if failed:
        print("CHECK_FAILED")
        for name in failed:
            print(f"failed {name}")
    if updates:
        print("UPDATES")
        for line in updates:
            print(line)
    elif not failed:
        print("NO_UPDATES")

if __name__ == "__main__":
    main()
