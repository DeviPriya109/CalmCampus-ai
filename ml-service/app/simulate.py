"""Invented students, for the tests and for study.py. The app never shows these days to anyone."""

from datetime import date, timedelta
from enum import StrEnum

import numpy as np

from .models import Day


class Kind(StrEnum):
    SAME_DAY = "same day"  # stress follows last night's sleep and today's workload
    DAY_BEFORE = "day before"  # sleep and workload show in the stress of the next day
    RISING = "rising"  # no link, but stress goes up by 2.5 points in the last 4 weeks
    NONE = "none"  # stress moves on its own, in slow waves


def student(seed: int, days: int, kind: Kind) -> list[Day]:
    random = np.random.default_rng(seed)
    result, before, mood, due, load = [], None, 0.0, 8.0, 0.0
    for i in range(days):
        due = max(0.0, 0.85 * due + random.normal(1.8, 3))
        load = 0.6 * load + random.normal(0, 0.8)
        sleep = float(np.clip(7 + random.normal(0, 1), 3, 11))
        study = float(np.clip(3.5 + load, 0, 12))
        if kind in (Kind.SAME_DAY, Kind.DAY_BEFORE):
            values = (due, sleep, study)
            cause = values if kind == Kind.SAME_DAY or before is None else before
            pull = 0.09 * (cause[0] - 12) - 0.45 * (cause[1] - 7) + 0.2 * (cause[2] - 3.5)
            before = values
            mood = 0.4 * mood + pull + random.normal(0, 0.5)
        else:
            mood = 0.6 * mood + random.normal(0, 0.8)
        level = 3 + mood
        if kind == Kind.RISING:
            level += 2.5 * max(0.0, (i - days + 28) / 27) - 0.6
        result.append(
            Day(
                day=date(2026, 1, 5) + timedelta(days=i),
                stress=int(np.clip(round(level), 1, 5)),
                energy=int(np.clip(round(3.2 + 0.5 * (sleep - 7) + random.normal(0, 0.7)), 1, 5)),
                sleep=round(sleep * 2) / 2,
                study=round(study * 2) / 2,
                breaks=int(random.integers(0, 6)),
                due_soon=round(due),
            )
        )
    return result
