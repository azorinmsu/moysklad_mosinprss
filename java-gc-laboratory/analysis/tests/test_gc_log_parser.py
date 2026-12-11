from pathlib import Path

from gc_log_parser import parse_pause_intervals, parse_safepoint_intervals, stw_ratio, union_ns


FIXTURE = Path(__file__).resolve().parents[2] / "experiments/src/test/resources/gc-logs/mixed-g1.log"


def test_comma_decimal_pause_is_parsed_and_concurrent_phase_is_excluded():
    log = FIXTURE.read_text()
    pauses = parse_pause_intervals(log)
    durations = [item.end_ns - item.start_ns for item in pauses]
    assert 1_250_000 in durations
    assert 10_000_000 in durations
    assert 5_500_000 not in durations
    assert 1_199_000 not in durations


def test_overlapping_gc_pause_and_safepoint_are_not_double_counted():
    log = FIXTURE.read_text()
    first_pause = parse_pause_intervals(log)[0]
    first_safepoint = parse_safepoint_intervals(log)[0]
    assert union_ns([first_pause, first_safepoint]) == 10_000_000


def test_stw_ratio_is_none_for_empty_window():
    assert stw_ratio("anything", 0) is None
