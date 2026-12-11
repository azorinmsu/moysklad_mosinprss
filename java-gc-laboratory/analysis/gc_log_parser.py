"""Unified logging parser for GC pauses and safepoints.

Decimal commas from non-English locales are accepted. Concurrent phases are not pauses.
Overlapping pause intervals are merged before the stop-the-world ratio is calculated.
Missing values stay None and are never replaced with zero.
"""

from __future__ import annotations

import re
from dataclasses import dataclass


_LINE = re.compile(
    r"^\[(?P<ts>[^\]]+)]\[(?P<uptime>\d+(?:[.,]\d+)?)s]\[[^\]]*]\[[^\]]*]\s*(?P<body>.*)$"
)
_DURATION = re.compile(r"(\d+(?:[.,]\d+)?)ms\s*$")
_SAFEPOINT = re.compile(r"At safepoint:\s*(\d+)\s*ns")


@dataclass(frozen=True)
class Interval:
    start_ns: int
    end_ns: int


def _millis(text: str) -> float:
    return float(text.replace(",", "."))


def _uptime_ns(text: str) -> int:
    return int(round(float(text.replace(",", ".")) * 1_000_000_000))


def parse_pause_intervals(log: str) -> list[Interval]:
    intervals: list[Interval] = []
    if not log:
        return intervals
    for line in log.splitlines():
        match = _LINE.match(line)
        if not match:
            continue
        body = match.group("body")
        if "Concurrent" in body:
            continue
        if "Pause" not in body:
            continue
        duration = _DURATION.search(body)
        if not duration:
            continue
        duration_ns = int(round(_millis(duration.group(1)) * 1_000_000))
        if duration_ns <= 0:
            continue
        end_ns = _uptime_ns(match.group("uptime"))
        intervals.append(Interval(end_ns - duration_ns, end_ns))
    return intervals


def parse_safepoint_intervals(log: str) -> list[Interval]:
    intervals: list[Interval] = []
    if not log:
        return intervals
    for line in log.splitlines():
        match = _LINE.match(line)
        if not match or "At safepoint:" not in match.group("body"):
            continue
        duration = _SAFEPOINT.search(match.group("body"))
        if not duration:
            continue
        duration_ns = int(duration.group(1))
        if duration_ns <= 0:
            continue
        end_ns = _uptime_ns(match.group("uptime"))
        intervals.append(Interval(end_ns - duration_ns, end_ns))
    return intervals


def union_ns(intervals: list[Interval]) -> int:
    ordered = sorted((item for item in intervals if item.end_ns > item.start_ns), key=lambda item: item.start_ns)
    if not ordered:
        return 0
    total = 0
    start = ordered[0].start_ns
    end = ordered[0].end_ns
    for item in ordered[1:]:
        if item.start_ns <= end:
            end = max(end, item.end_ns)
        else:
            total += end - start
            start = item.start_ns
            end = item.end_ns
    return total + (end - start)


def stw_ratio(log: str, window_ns: int) -> float | None:
    if window_ns <= 0:
        return None
    pauses = parse_pause_intervals(log)
    safepoints = parse_safepoint_intervals(log)
    return union_ns(pauses + safepoints) / window_ns
