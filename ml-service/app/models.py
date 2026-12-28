"""The JSON that goes in and out of this service."""

from datetime import date
from enum import StrEnum
from typing import Annotated

from pydantic import BaseModel, ConfigDict, Field, field_validator
from pydantic.alias_generators import to_camel

Scale = Annotated[int, Field(ge=1, le=5)]
Hours = Annotated[float, Field(ge=0, le=24)]


class Model(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


class Day(Model):
    """One check-in. There is no name or user number: this service does not need to know whose days these are."""

    day: date
    stress: Scale
    energy: Scale
    sleep: Hours
    study: Hours
    breaks: Annotated[int, Field(ge=0, le=50)]
    due_soon: Annotated[float, Field(ge=0)]  # open hours of work due within 7 days


class Days(Model):
    days: Annotated[list[Day], Field(max_length=400)]

    @field_validator("days")
    @classmethod
    def in_order(cls, days: list[Day]) -> list[Day]:
        if len({d.day for d in days}) < len(days):
            raise ValueError("A day appears twice.")
        return sorted(days, key=lambda d: d.day)


class Direction(StrEnum):
    RISING = "RISING"
    FALLING = "FALLING"
    STEADY = "STEADY"


class Trend(Model):
    measure: str
    direction: Direction
    change: float  # average of the last 2 weeks minus the 2 weeks before


class Link(Model):
    """How stress differs between the lower and the higher half of the days, sorted by one habit."""

    measure: str
    middle: float
    stress_low: float
    stress_high: float
    clear: bool


class Reason(Model):
    measure: str
    effect: float  # how many points this moves the forecast away from the student's average


class Forecast(Model):
    day: date
    stress: float
    usual_error: float
    simple_error: float
    tested_days: int
    helps: bool  # false: the model is no better than a simple guess, so the forecast should not be shown
    reasons: list[Reason]


class Analysis(Model):
    trends: list[Trend] | None  # None: not enough days yet
    links: list[Link] | None
    forecast: Forecast | None
