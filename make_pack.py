#!/usr/bin/env python3
"""Builds kittyclient.mrpack: your jar plus mods that the launcher downloads from Modrinth."""
import glob, json, re, urllib.parse, urllib.request, zipfile

GAME, LOADER, API = "1.21.11", "0.18.4", "https://api.modrinth.com/v2"
MODS = ["Fabric API", "Fabric Language Kotlin", "Iris Shaders", "EvergreenHUD", "VanillaHUD", "PolyPlus",
        "PolyBlur", "PolyCrosshair", "PolyNametag", "PolySprint", "PolyTime", "PolyWeather", "Chatting",
        "ChatTweaks", "Redaction", "Sodium", "Lithium", "Entity Culling", "ImmediatelyFast", "FerriteCore",
        "CrashPatch", "OverflowParticles", "ScalableLux", "Concurrent Chunk Management Engine",
        "3D Skin Layers", "Wavey Capes", "Zoomify", "Freelook", "Shulker Box Tooltip", "CIT Resewn",
        "Clean F3", "TNT Countdown", "Custom Block Highlight", "Skyblocker", "SkyCubed", "SkyOcean",
        "Catharsis", "HyInfo", "Simple Voice Chat", "Controlify", "Fix Keyboard on Linux",
        "MacOS Input Fixes", "No Chat Restrictions"]
SHADERS = ["BSL Shaders", "Complementary Shaders - Reimagined", "Complementary Shaders - Unbound"]

def get(path, **query):
    url = API + path + ("?" + urllib.parse.urlencode(query) if query else "")
    request = urllib.request.Request(url, headers={"User-Agent": "kitty-client-pack-builder"})
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)

def norm(text):
    return re.sub(r"[^a-z0-9]", "", text.lower())

def find(name, kind):
    """Exact name or slug matches only, so a look-alike is never picked."""
    hits = get("/search", query=name, limit=20, facets=json.dumps([[f"project_type:{kind}"]]))["hits"]
    for hit in sorted(hits, key=lambda h: -h["downloads"]):
        title = hit["title"]
        names = {norm(title), norm(re.split(r" [-|:] |[(\[]", title)[0]), norm(hit["slug"])}
        if norm(name) in names:
            return hit
    return None

def build(jars, out="kittyclient.mrpack", report="mods-report.txt"):
    files, seen, lines = [], set(), []

    def add(project, label, folder, loader):
        if project in seen:
            return True
        versions = get(f"/project/{project}/version", loaders=json.dumps([loader]),
                       game_versions=json.dumps([GAME]))
        if not versions:
            return False
        seen.add(project)
        version = next((v for v in versions if v["version_type"] == "release"), versions[0])
        file = next((f for f in version["files"] if f["primary"]), version["files"][0])
        files.append({"path": f"{folder}/{file['filename']}", "downloads": [file["url"]],
                      "fileSize": file["size"],
                      "hashes": {k: file["hashes"][k] for k in ("sha1", "sha512")}})
        for dep in version["dependencies"]:
            if dep["dependency_type"] == "required" and dep["project_id"]:
                if not add(dep["project_id"], "dependency", "mods", "fabric"):
                    lines.append(f"WARNING: {label} needs {dep['project_id']}, which has no {GAME} build")
        return True

    for names, kind, folder, loader in ((MODS, "mod", "mods", "fabric"), (SHADERS, "shader", "shaderpacks", "iris")):
        for name in names:
            try:
                hit = find(name, kind)
                if hit is None:
                    lines.append(f"MISSING  {name}: not found on Modrinth")
                elif add(hit["project_id"], name, folder, loader):
                    lines.append(f"ADDED    {name} (by {hit['author']}, modrinth.com/{kind}/{hit['slug']})")
                else:
                    lines.append(f"MISSING  {name}: no {GAME} build")
            except Exception as error:
                lines.append(f"ERROR    {name}: {error}")

    index = {"formatVersion": 1, "game": "minecraft", "versionId": "1.0", "name": "Kitty Client",
             "files": files, "dependencies": {"minecraft": GAME, "fabric-loader": LOADER}}
    with zipfile.ZipFile(out, "w") as pack:
        pack.writestr("modrinth.index.json", json.dumps(index, indent=2))
        for jar in jars:
            pack.write(jar, "overrides/mods/" + jar.split("/")[-1])
    with open(report, "w") as f:
        f.write("\n".join(lines) + "\n")
    print("\n".join(lines))

if __name__ == "__main__":
    jars = [j for j in glob.glob("build/libs/*.jar") if not j.endswith(("-sources.jar", "-dev.jar"))]
    if not jars:
        raise SystemExit("Build the jar first: ./gradlew build")
    build(jars)
