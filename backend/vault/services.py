"""Audiology calculation helpers (Pure-Tone Average, WHO severity, comparison)."""
from __future__ import annotations

from collections.abc import Iterable
from decimal import Decimal, ROUND_HALF_UP

PTA_FREQUENCIES = (500, 1000, 2000, 4000)
STANDARD_FREQUENCIES = (125, 250, 500, 1000, 2000, 4000, 8000)


def compute_pta(thresholds: Iterable[dict | object], ear: str, conduction: str = "air") -> Decimal | None:
    """Compute Pure-Tone Average (dB HL) across 500, 1000, 2000, 4000 Hz.

    Falls back to available frequencies among PTA_FREQUENCIES if fewer than 4 are stored.
    """
    values: list[int] = []
    for item in thresholds:
        if isinstance(item, dict):
            item_ear = item.get("ear")
            item_cond = item.get("conduction", "air")
            freq = item.get("frequency_hz")
            db = item.get("threshold_db")
        else:
            item_ear = item.ear
            item_cond = item.conduction
            freq = item.frequency_hz
            db = item.threshold_db

        if item_ear == ear and item_cond == conduction and freq in PTA_FREQUENCIES and db is not None:
            values.append(int(db))

    if not values:
        return None
    avg = Decimal(sum(values)) / Decimal(len(values))
    return avg.quantize(Decimal("0.1"), rounding=ROUND_HALF_UP)


def classify_severity(pta_db: Decimal | float | None) -> str:
    """Classify hearing loss grade based on WHO/ASHA Pure-Tone Average thresholds."""
    if pta_db is None:
        return "unknown"
    val = float(pta_db)
    if val <= 25:
        return "normal"
    if val <= 40:
        return "mild"
    if val <= 55:
        return "moderate"
    if val <= 70:
        return "moderately_severe"
    if val <= 90:
        return "severe"
    return "profound"


def worst_severity(left_pta: Decimal | None, right_pta: Decimal | None) -> str:
    """Return the more pronounced severity across left and right ears."""
    if left_pta is None and right_pta is None:
        return "unknown"
    candidates = [v for v in (left_pta, right_pta) if v is not None]
    return classify_severity(max(candidates))


def compare_audiograms(base_record, other_record) -> dict:
    """Compare frequency thresholds between two audiogram records.

    Positive delta_db means threshold increased (sensitivity worsened in `other_record`).
    """
    base_map = {
        (t.ear, t.conduction, t.frequency_hz): t.threshold_db
        for t in base_record.thresholds.all()
    }
    other_map = {
        (t.ear, t.conduction, t.frequency_hz): t.threshold_db
        for t in other_record.thresholds.all()
    }

    keys = sorted(set(base_map.keys()) | set(other_map.keys()), key=lambda k: (k[0], k[1], k[2]))
    deltas = []
    for ear, conduction, freq in keys:
        base_db = base_map.get((ear, conduction, freq))
        other_db = other_map.get((ear, conduction, freq))
        delta = (other_db - base_db) if (base_db is not None and other_db is not None) else None
        deltas.append(
            {
                "ear": ear,
                "conduction": conduction,
                "frequency_hz": freq,
                "base_db": base_db,
                "other_db": other_db,
                "delta_db": delta,
            }
        )

    left_delta = None
    if base_record.left_pta_db is not None and other_record.left_pta_db is not None:
        left_delta = float(other_record.left_pta_db - base_record.left_pta_db)

    right_delta = None
    if base_record.right_pta_db is not None and other_record.right_pta_db is not None:
        right_delta = float(other_record.right_pta_db - base_record.right_pta_db)

    return {
        "base": {
            "id": base_record.id,
            "title": base_record.title,
            "test_date": base_record.test_date.isoformat(),
            "left_pta_db": float(base_record.left_pta_db) if base_record.left_pta_db is not None else None,
            "right_pta_db": float(base_record.right_pta_db) if base_record.right_pta_db is not None else None,
            "overall_severity": base_record.overall_severity,
        },
        "other": {
            "id": other_record.id,
            "title": other_record.title,
            "test_date": other_record.test_date.isoformat(),
            "left_pta_db": float(other_record.left_pta_db) if other_record.left_pta_db is not None else None,
            "right_pta_db": float(other_record.right_pta_db) if other_record.right_pta_db is not None else None,
            "overall_severity": other_record.overall_severity,
        },
        "left_pta_delta_db": round(left_delta, 1) if left_delta is not None else None,
        "right_pta_delta_db": round(right_delta, 1) if right_delta is not None else None,
        "deltas": deltas,
    }
