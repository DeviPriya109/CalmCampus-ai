"""How often is the analysis right, and how often does it see patterns that are not there?

Runs on invented students, because only there the truth is known. The results are in docs/ANALYSIS.md.
"""

import os

os.environ["OMP_NUM_THREADS"] = "1"

from concurrent.futures import ProcessPoolExecutor  # noqa: E402

import numpy as np  # noqa: E402

from app.analysis import analyse  # noqa: E402
from app.models import Direction  # noqa: E402
from app.simulate import Kind, student  # noqa: E402

STUDENTS = 200


def run(case: tuple[int, int, Kind]) -> tuple:
    result = analyse(student(*case))
    clear = {link.measure: link.clear for link in result.links or []}
    stress = result.trends[0].direction != Direction.STEADY
    f = result.forecast
    return clear.get("due_soon", False), clear.get("breaks", False), stress, f.helps, f.usual_error, f.simple_error


if __name__ == "__main__":
    print("stress follows   days  due-soon link  breaks link  stress trend  forecast shown  its error  simple guess")
    with ProcessPoolExecutor(4) as pool:
        for kind in Kind:
            for days in (30, 60, 90):
                rows = np.array(list(pool.map(run, [(seed, days, kind) for seed in range(STUDENTS)], chunksize=10)), float)
                shown = rows[rows[:, 3] == 1]
                share = "".join(f"{v:>13.0%}" for v in rows[:, :4].mean(0))
                errors = "".join(f"{v:>13.2f}" for v in shown[:, 4:].mean(0)) if len(shown) else f"{'-':>13}{'-':>13}"
                print(f"{kind:15} {days:>5}{share}{errors}", flush=True)
