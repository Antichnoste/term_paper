from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile

ROOT = Path(__file__).resolve().parents[1]
FILES = [
    ".editorconfig",
    ".gitignore",
    "README.md",
    "build.gradle",
    "settings.gradle",
    "gradlew",
    "gradlew.bat",
    "client/index.html",
    "client/package.json",
    "client/package-lock.json",
    "client/vite.config.js",
    "docs/API.md",
    "docs/class-architecture-final.png",
    "docs/physical-names.json",
]

(ROOT / "build").mkdir(exist_ok=True)
with ZipFile(ROOT / "build/Pathologic_stage_4.zip", "w", ZIP_DEFLATED) as archive:
    for name in FILES:
        archive.write(ROOT / name, name)

    for directory in ("gradle", "src", "sql", "scripts", "client/src", "client/public"):
        for file in sorted((ROOT / directory).rglob("*")):
            if file.name in {"build_class_diagram.py", "render_diagram.cjs"}:
                continue
            if file.is_file() and "__pycache__" not in file.parts:
                archive.write(file, file.relative_to(ROOT).as_posix())
