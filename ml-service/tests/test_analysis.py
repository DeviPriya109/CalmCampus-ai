from datetime import date, timedelta

import pytest
from fastapi.testclient import TestClient

from app.analysis import analyse, forecast, links, shift_test, trends
from app.main import app
from app.models import Day, Direction
from app.simulate import Kind, student


def make(stress: list[int], **values) -> list[Day]:
    base = {"energy": 3, "sleep": 7, "study": 3, "breaks": 2, "due_soon": 5} | values
    return [Day(day=date(2026, 3, 1) + timedelta(days=i), stress=s, **base) for i, s in enumerate(stress)]


def stress_trend(stress: list[int]) -> Direction:
    return trends(make(stress))[0].direction


def test_too_few_days_give_no_answer():
    result = analyse(make([3] * 11))
    assert result.trends is result.links is result.forecast is None
    assert analyse([]).trends is None
    assert forecast(make([3, 4] * 14)) is None  # 28 days are only 27 pairs


def test_finds_the_direction_of_a_trend():
    assert stress_trend([1] * 7 + [2] * 7 + [3] * 7 + [4] * 7) == Direction.RISING
    assert stress_trend([4] * 7 + [3] * 7 + [2] * 7 + [1] * 7) == Direction.FALLING
    assert stress_trend([2, 2, 3, 2, 3, 2, 3, 4, 3, 3, 4, 3, 4, 4] * 2) == Direction.STEADY


def test_a_rise_in_whole_numbers_is_still_a_rise():
    days = make([2, 3, 2, 1, 3, 2, 3, 2, 3, 3, 2, 4, 3, 3, 4, 3, 4, 3, 4, 2, 4, 4, 3, 4, 5, 4, 4, 4])
    assert (trends(days)[0].direction, trends(days)[0].change) == (Direction.RISING, 1.1)


def test_a_few_bad_days_are_not_a_trend():
    assert stress_trend([2] * 26 + [5, 5]) == Direction.STEADY


def test_a_trend_only_uses_the_last_four_weeks():
    assert stress_trend([1] * 14 + [5] * 14 + [3] * 28) == Direction.STEADY


def test_compares_stress_between_shorter_and_longer_nights():
    stress = [4 if c == "x" else 2 for c in "x..xx.x...x.x....xx..x.xxx...x..x"]
    days = [d.model_copy(update={"sleep": 5 if d.stress == 4 else 8}) for d in make(stress)]
    sleep = next(link for link in links(days) if link.measure == "sleep")
    assert (sleep.middle, sleep.stress_low, sleep.stress_high, sleep.clear) == (8, 4, 2, True)
    assert [link.measure for link in links(days)] == ["sleep"]  # the other habits never change


def test_moving_a_series_keeps_the_groups_together():
    slow = [0] * 15 + [1] * 15
    assert shift_test(slow, slow) > 0.05  # one long group each: this could easily be chance
    assert shift_test([3] * 30, slow) == 1


def test_forecast_learns_a_real_pattern():
    result = forecast(student(1, 90, Kind.DAY_BEFORE))
    assert result.helps and result.usual_error < result.simple_error
    assert result.day == date(2026, 1, 5) + timedelta(days=90)
    assert result.tested_days == 89 - 14


def test_forecast_is_held_back_when_there_is_nothing_to_learn():
    held_back = [not forecast(student(seed, 60, Kind.NONE)).helps for seed in range(20)]
    assert sum(held_back) >= 14


def test_forecast_never_uses_later_days_for_its_error():
    """Changing the last day may change only the error of that day."""
    days = student(3, 60, Kind.DAY_BEFORE)
    changed = [*days[:-1], days[-1].model_copy(update={"stress": 1 if days[-1].stress > 2 else 5})]
    before, after = forecast(days), forecast(changed)
    assert abs(before.usual_error - after.usual_error) * before.tested_days <= 4.5


def test_missing_days_are_not_joined():
    days = student(2, 60, Kind.DAY_BEFORE)
    assert forecast(days[::2]) is None  # no day is followed by the next one


@pytest.mark.parametrize("change", [{"stress": 6}, {"sleep": 30}, {"breaks": -1}])
def test_api_refuses_impossible_values(change):
    day = make([3])[0].model_dump(mode="json", by_alias=True) | change
    assert TestClient(app).post("/analyse", json={"days": [day]}).status_code == 422


def test_api_sorts_days_and_refuses_duplicates():
    client = TestClient(app)
    days = [d.model_dump(mode="json", by_alias=True) for d in student(1, 60, Kind.DAY_BEFORE)]
    body = client.post("/analyse", json={"days": days}).json()
    assert body == client.post("/analyse", json={"days": days[::-1]}).json()
    assert {"day", "usualError", "helps"} <= set(body["forecast"])
    assert client.post("/analyse", json={"days": [days[0], days[0]]}).status_code == 422
