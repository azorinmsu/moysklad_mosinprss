from metrics_analyzer import compare, live_set_trend, percentile


def test_percentile_interpolates_and_empty_is_none():
    assert percentile([], 50) is None
    assert percentile([1.0, 2.0, 3.0, 4.0], 50) == 2.5


def test_live_set_uses_post_gc_points_and_keeps_nulls_out():
    assert live_set_trend([None, 100.0, None]) == "INCONCLUSIVE"
    assert live_set_trend([100, 110, 120, 400, 420]) == "GROWING"
    assert live_set_trend([100, 110, 105, 108]) == "STABLE"


def test_missing_measurement_is_not_zero():
    assert compare(None, 10)["delta"] is None
    assert compare(10, 7)["ratio"] == 0.7
