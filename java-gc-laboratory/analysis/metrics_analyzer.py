"""Percentiles, post-GC live-set trends and comparisons.

A rising heap-used sample between collections is not treated as a leak.
Null measurements stay null.
"""

from __future__ import annotations

import math


def percentile(values: list[float], pct: float) -> float | None:
    if not values:
        return None
    if pct < 0 or pct > 100:
        raise ValueError("percentile must be inside [0, 100]")
    ordered = sorted(values)
    if len(ordered) == 1 or pct == 0:
        return ordered[0]
    rank = (pct / 100.0) * (len(ordered) - 1)
    low = math.floor(rank)
    high = math.ceil(rank)
    if low == high:
        return ordered[low]
    weight = rank - low
    return ordered[low] * (1.0 - weight) + ordered[high] * weight


def live_set_trend(after_gc_bytes: list[float | None]) -> str:
    """Classify the post-GC live set. None samples are ignored, never coerced to zero."""
    points = [value for value in after_gc_bytes if value is not None]
    if len(points) < 3:
        return "INCONCLUSIVE"
    first = sum(points[:2]) / 2
    last = sum(points[-2:]) / 2
    if last > first * 1.25 and points[-1] > points[0]:
        return "GROWING"
    return "STABLE"


def compare(before: float | None, after: float | None) -> dict:
    if before is None or after is None:
        return {"before": before, "after": after, "delta": None, "ratio": None}
    return {
        "before": before,
        "after": after,
        "delta": after - before,
        "ratio": None if before == 0 else after / before,
    }
