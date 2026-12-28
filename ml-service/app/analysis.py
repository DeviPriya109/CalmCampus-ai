"""Looks for patterns in the check-ins of ONE student.

Every part has a guard against seeing patterns in chance:
trends need a clear order in time, links need a permutation test,
and the forecast must beat a simple guess on days the model had not seen.
"""

from datetime import timedelta

import numpy as np
from scipy.stats import kendalltau, rankdata
from sklearn.linear_model import RidgeCV
from sklearn.pipeline import make_pipeline
from sklearn.preprocessing import StandardScaler

from .models import Analysis, Day, Direction, Forecast, Link, Reason, Trend

TREND_WINDOW = 28  # days
HALF_MIN = 6  # check-ins in each half of the window
TREND_LIMIT = 0.001
LINK_MIN = 28  # check-ins
PAIRS_MIN = 28  # days that are followed by another check-in
TRAIN_MIN = 14
SMALLEST_CHANGE = 0.5  # between the two halves: points of 5, or hours
MUST_BEAT = 0.95  # the model's error must be at least 5% smaller than that of the best simple guess

FEATURES = ("stress", "energy", "sleep", "study", "breaks", "due_soon")


def analyse(days: list[Day]) -> Analysis:
    return Analysis(trends=trends(days), links=links(days), forecast=forecast(days))


def column(days: list[Day], measure: str) -> np.ndarray:
    return np.array([getattr(d, measure) for d in days], dtype=float)


# --- Trends -----------------------------------------------------------------


def trends(days: list[Day]) -> list[Trend] | None:
    recent = [d for d in days if d.day > days[-1].day - timedelta(days=TREND_WINDOW)] if days else []
    middle = recent[-1].day - timedelta(days=TREND_WINDOW // 2) if recent else None
    late = np.array([d.day > middle for d in recent], dtype=bool)
    if min(late.sum(), (~late).sum()) < HALF_MIN:
        return None
    return [trend(measure, column(recent, measure), late) for measure in ("stress", "energy", "sleep", "study")]


def trend(measure: str, values: np.ndarray, late: np.ndarray) -> Trend:
    """Kendall's test asks: do later days have higher values more often than chance explains?

    It only compares which value is higher, so it suits ratings from 1 to 5. The limit is much stricter than the usual 5%,
    because the test assumes independent days, but stressful days come in groups. In study.py, this limit
    gives a false trend for about 5% of the students. A limit of 1% gave three times as many.
    """
    change = values[late].mean() - values[~late].mean()
    tau, p = kendalltau(np.arange(len(values)), values)
    clear = p <= TREND_LIMIT and abs(change) >= SMALLEST_CHANGE and tau * change > 0
    direction = Direction.STEADY if not clear else Direction.RISING if change > 0 else Direction.FALLING
    return Trend(measure=measure, direction=direction, change=round(float(change), 1))


# --- Links between habits and stress ----------------------------------------


def links(days: list[Day]) -> list[Link] | None:
    if len(days) < LINK_MIN:
        return None
    stress = column(days, "stress")
    found = []
    for measure in ("sleep", "study", "breaks", "due_soon"):
        values = column(days, measure)
        middle = float(np.median(values))
        low = values < middle
        if low.sum() < 5:  # the habit hardly changes, so there is nothing to compare
            continue
        found.append(
            Link(
                measure=measure,
                middle=round(middle, 1),
                stress_low=round(stress[low].mean(), 1),
                stress_high=round(stress[~low].mean(), 1),
                clear=shift_test(values, stress) <= 0.05,
            )
        )
    return found


def shift_test(x: np.ndarray, y: np.ndarray) -> float:
    """How often is the link at least this strong when one series is moved in time?

    A usual permutation test mixes the days completely. But stressful days come in groups, so two unrelated
    habits can look linked by chance. Moving the series as a whole keeps these groups together.
    """
    x, y = rankdata(x), rankdata(y)
    if x.std() == 0 or y.std() == 0:
        return 1.0
    real = abs(np.corrcoef(x, y)[0, 1])
    moved = [abs(np.corrcoef(np.roll(x, shift), y)[0, 1]) for shift in range(1, len(x))]
    return float((1 + np.sum(np.array(moved) >= real - 1e-9)) / len(x))


# --- Forecast for the next day ----------------------------------------------


def features(day: Day) -> list[float]:
    next_day = day.day + timedelta(days=1)
    return [float(getattr(day, f)) for f in FEATURES] + [float(next_day.weekday() >= 5)]


def ridge():
    """Linear regression that keeps its weights small, because there are few days and 7 features."""
    return make_pipeline(StandardScaler(), RidgeCV(alphas=np.logspace(-1, 3, 13)))


def forecast(days: list[Day]) -> Forecast | None:
    pairs = [(a, b) for a, b in zip(days, days[1:], strict=False) if b.day - a.day == timedelta(days=1)]
    if len(pairs) < PAIRS_MIN:
        return None
    x = np.array([features(a) for a, _ in pairs])
    y = np.array([b.stress for _, b in pairs], dtype=float)

    # Walk through time: for each test day, train only on the days before it.
    model_errors, same_errors, average_errors = [], [], []
    for i in range(TRAIN_MIN, len(pairs)):
        guess = np.clip(ridge().fit(x[:i], y[:i]).predict(x[i : i + 1])[0], 1, 5)
        model_errors.append(abs(guess - y[i]))
        same_errors.append(abs(pairs[i][0].stress - y[i]))  # simple guess 1: same as the day before
        average_errors.append(abs(y[max(0, i - 7) : i].mean() - y[i]))  # simple guess 2: average of the last week
    error, simple = np.mean(model_errors), min(np.mean(same_errors), np.mean(average_errors))

    model = ridge().fit(x, y)
    scaler, regression = model.steps[0][1], model.steps[1][1]
    today = np.array([features(days[-1])])
    effects = scaler.transform(today)[0] * regression.coef_
    names = (*FEATURES, "weekend")
    order = np.argsort(-np.abs(effects))
    return Forecast(
        day=days[-1].day + timedelta(days=1),
        stress=round(float(np.clip(model.predict(today)[0], 1, 5)), 1),
        usual_error=round(float(error), 2),
        simple_error=round(float(simple), 2),
        tested_days=len(model_errors),
        helps=bool(error <= MUST_BEAT * simple),
        reasons=[Reason(measure=names[i], effect=round(float(effects[i]), 2)) for i in order[:3] if abs(effects[i]) >= 0.05],
    )
