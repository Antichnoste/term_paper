"""Подготавливает SQL для общей схемы helios, не меняя строковые значения и статусы."""

from pathlib import Path
import re
import json

ROOT = Path(__file__).resolve().parent.parent
sql = ROOT / "sql"
target = sql / "helios"
target.mkdir(exist_ok=True)
sources = [
    p for p in sql.glob("*.sql") if p.name not in ["create_database.sql", "drop_database.sql"]
]
objects = set()
for p in sources:
    text = p.read_text(encoding="utf-8")
    objects.update(
        re.findall(
            r"CREATE (?:TABLE|VIEW|FUNCTION|PROCEDURE|TRIGGER|(?:UNIQUE )?INDEX)\s+(\w+)",
            text,
            re.I,
        )
    )
names = "|".join(sorted(map(re.escape, objects), key=len, reverse=True))
pattern = re.compile(r"'(?:''|[^'])*'|--[^\n]*|/\*.*?\*/|\b(?:" + names + r")\b", re.S)


def prefix_sql(source):
    def token(match):
        value = match[0]
        if value.startswith(("'", "--", "/*")):
            return value
        return "pathologic_" + value

    return pattern.sub(token, source)


for p in sources:
    original = p.read_text(encoding="utf-8")
    # Сохраняем пути команд psql; преобразуем только SQL-код.
    transformed = (
        "\n".join(
            line if line.startswith("\\") else prefix_sql(line) for line in original.splitlines()
        )
        + "\n"
    )
    (target / p.name).write_text(transformed, encoding="utf-8", newline="\n")
# JDBC использует те же физические имена, что и подготовленные функции и представления.
for filename in ["CriticalOperations.java", "ViewRepository.java"]:
    p = ROOT / "src/main/java/ru/itmo/pathologic/repository" / filename
    text = p.read_text(encoding="utf-8")
    for name in [
        "change_quarantine",
        "dispatch_delivery",
        "finish_trip",
        "receive_resource",
        "finish_expedition",
        "complete_relocation",
        "public_map",
        "stock",
    ]:
        text = re.sub(r"(?<!pathologic_)\b" + name + r"\b", "pathologic_" + name, text)
    text = text.replace(
        "public List<Views.StockView> pathologic_stock()", "public List<Views.StockView> stock()"
    )
    p.write_text(text, encoding="utf-8")
(ROOT / "docs/physical-names.json").write_text(
    json.dumps({name: "pathologic_" + name for name in sorted(objects)}, indent=2), encoding="utf-8"
)
print("Prepared isolated helios objects:", len(objects))
