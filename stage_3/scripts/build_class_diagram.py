"""Создает редактируемую UML-диаграмму с именами реализованных классов."""

from pathlib import Path
from html import escape

ROOT = Path(__file__).resolve().parent.parent
parts = [
    """<svg xmlns="http://www.w3.org/2000/svg" width="1540" height="960" viewBox="0 0 1540 960">
<defs><marker id="arrow" markerWidth="12" markerHeight="12" refX="10" refY="6" orient="auto"><path d="M1,1 L10,6 L1,11" fill="none" stroke="#222" stroke-width="1.5"/></marker></defs>
<rect width="1540" height="960" fill="white"/>
<style>text{font-family:Arial,sans-serif;fill:#111}.title{font-size:25px;font-weight:700}.name{font-size:23px;font-weight:700}.method{font-size:20px}.small{font-size:19px}.box{fill:white;stroke:#222;stroke-width:1.6}.edge{fill:none;stroke:#333;stroke-width:1.5;stroke-dasharray:7 5;marker-end:url(#arrow)}</style>"""
]


def text(x, y, value, cls="method", anchor="start"):
    parts.append(
        f'<text x="{x}" y="{y}" class="{cls}" text-anchor="{anchor}">{escape(value)}</text>'
    )


def box(x, y, w, h, title, lines):
    parts.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" class="box"/>')
    text(x + w / 2, y + 28, title, "name", "middle")
    parts.append(f'<path d="M{x},{y+39} H{x+w}" stroke="#222"/>')
    for i, line in enumerate(lines):
        text(x + 14, y + 65 + i * 26, line)


def edge(points):
    parts.append(f'<path d="{points}" class="edge"/>')


text(170, 34, "controller: REST + DTO", "title", "middle")
text(640, 34, "service: @Transactional", "title", "middle")
text(1202, 34, "repository / PostgreSQL", "title", "middle")
rows = [
    ("AuthController", "AccountService", ["+ register(command) / profile()"]),
    ("CatalogController", "CatalogService", ["+ publicMap() : List<MapView>"]),
    ("QuarantineController", "QuarantineService", ["+ change(command) : OrderVersionView"]),
    ("ResearchController", "ResearchService", ["+ finish(id, result) : ExpeditionView"]),
    ("MedicalController", "MedicalService", ["+ schedule(command) / examine(id, result)"]),
    ("ResourceController", "ResourceService", ["+ inspect(id, result) / receive(trip, resource)"]),
    ("TripController", "TripService", ["+ dispatch(id) / finish(id, result)"]),
    ("RelocationController", "RelocationService", ["+ create(command) / finish(id)"]),
]
for i, (controller, service, methods) in enumerate(rows):
    y = 66 + i * 94
    box(20, y, 300, 80, controller, ["+ REST endpoints"])
    box(420, y, 440, 80, service, methods)
    edge(f"M320,{y+40} H410")

box(
    970,
    66,
    480,
    190,
    "«interface» JpaRepository<T, ID>",
    [
        "+ findById(id) / saveAndFlush(entity)",
        "20 интерфейсов Spring Data JPA",
        "ApplicationUserRepository, TripItemRepository,",
        "CourierTripRepository и остальные",
        "Репозитории: lockById() → блокировка",
    ],
)
box(
    970,
    288,
    480,
    101,
    "ViewRepository",
    [
        "+ publicMap() / stock()",
        "JdbcTemplate → два SQL-представления",
    ],
)
box(
    970,
    422,
    480,
    236,
    "CriticalOperations",
    [
        "+ changeQuarantine(...)",
        "+ dispatchDelivery(...) / finishTrip(...)",
        "+ receiveResource(...)",
        "+ finishExpedition(...)",
        "+ completeRelocation(...)",
        "EntityManager.flush() → JDBC → clear()",
        "@Transactional(MANDATORY)",
    ],
)
box(
    970,
    691,
    480,
    114,
    "«database» PostgreSQL: studs",
    [
        "s466113.pathologic_*",
        "20 таблиц • 2 представления • 6 операций",
    ],
)
# Зависимости слоев: наконечники стрелок разнесены, чтобы связи оставались различимыми.
edge("M860,106 H960")
text(870, 92, "JPA", "small")
edge("M860,200 H910 V328 H960")
text(872, 222, "JDBC", "small")
edge("M860,294 H890 V462 H960")
edge("M860,388 H904 V514 H960")
edge("M860,576 H960")
edge("M860,670 H920 V618 H960")
edge("M860,764 H940 V644 H960")
edge("M1210,658 V680")
text(1235, 679, "SELECT / CALL", "small")
edge("M1450,160 H1480 V718 H1460")
edge("M1450,336 H1510 V760 H1460")
parts.append('<path d="M20,837 H1450" stroke="#aaa"/>')
box(
    20,
    855,
    440,
    87,
    "AccessPolicy / UserPrincipal",
    [
        "Роль и автор из серверной HTTP-сессии",
    ],
)
box(
    490,
    855,
    480,
    87,
    "PersistenceSupport",
    [
        "saveAndFlush() + refresh() / audit()",
    ],
)
box(
    1000,
    855,
    450,
    87,
    "«entity» / «record»",
    [
        "20 JPA-сущностей / Commands / Views",
    ],
)
parts.append("</svg>")
(ROOT / "docs/class-architecture.svg").write_text("\n".join(parts), encoding="utf-8")
print("docs/class-architecture.svg")
