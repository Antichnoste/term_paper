"""Упаковывает исходники этапа для переноса на helios."""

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
    "docs/API.md",
    "docs/physical-names.json",
]

with ZipFile(ROOT / "Pathologic_stage_3.zip", "w", ZIP_DEFLATED) as archive:
    for name in FILES:
        archive.write(ROOT / name, name)

    for directory in ("gradle", "src", "sql", "scripts"):
        for file in sorted((ROOT / directory).rglob("*")):
            if file.is_file() and "__pycache__" not in file.parts:
                archive.write(file, file.relative_to(ROOT).as_posix())
