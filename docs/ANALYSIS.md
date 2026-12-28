# Analysis

The ML service looks at the days of **one** student. It is not trained on other people: there is no good public dataset for this, and stress ratings mean something different for everyone. The price is little data, so each part has a guard against seeing patterns in chance.

## Trends

The last 2 weeks are compared with the 2 weeks before. A trend is reported if the averages differ by at least 0.5 and Kendall's test finds a clear order in time.

Kendall's test only asks which of two days has the higher value. That suits ratings from 1 to 5. An earlier version used the Theil-Sen slope and missed clear rises, because whole numbers create many equal values.

The test assumes that days are independent. They are not: stressful days come in groups. With the usual strict limit of 1%, about 14% of students without a trend got one. The limit is now 0.1%, which brings this to about 5%.

## Links between habits and stress

The days are split in two halves, such as shorter and longer nights, and their average stress is compared. The link counts as clear if a **shift test** agrees: one series is moved along the calendar by 1, 2, 3 ... days. If the real link is stronger than at least 95% of the moved ones, it is probably not chance. Moving the whole series keeps groups of stressful days together. Mixing single days would destroy them and find too many links.

## Forecast

Ridge regression, which is linear regression that keeps its weights small. It uses today's stress, energy, sleep, study hours, breaks and work due soon, and whether tomorrow is a weekend. With 28 to 90 days, a larger model would only memorise the past.

**Walk-forward test:** for each past day from the 15th on, the model is trained only on the days before it and predicts it. Its average error is compared with two simple guesses: the same as today, and the average of the last 7 days. The forecast is shown only if its error is at least 5% smaller than that of the better guess.

"What moves it most" shows weight × value for each input, measured from the student's average. That is exact for a linear model.

## Measured on invented students

`python study.py` runs 200 invented students for each row. "None" and "rising" students have no link between habits and stress. "Breaks" never matter for anyone.

| Stress follows | Days | Workload link found | Breaks link claimed | Trend in stress | Forecast shown | Its error | Simple guess |
|---|---:|---:|---:|---:|---:|---:|---:|
| Same day | 30 | 40% | 4% | 8% | 16% | 0.64 | 0.72 |
| Same day | 60 | 84% | 4% | 16% | 12% | 0.66 | 0.73 |
| Same day | 90 | 96% | 4% | 10% | 15% | 0.69 | 0.75 |
| Day before | 30 | 7% | 4% | 10% | 48% | 0.55 | 0.71 |
| Day before | 60 | 33% | 4% | 18% | 85% | 0.53 | 0.68 |
| Day before | 90 | 62% | 5% | 8% | 94% | 0.52 | 0.67 |
| Rising | 30 | 6% | 4% | 52% | 2% | 0.62 | 0.75 |
| Rising | 60 | 8% | 4% | 51% | 0% | - | - |
| Rising | 90 | 5% | 6% | 50% | 0% | 0.80 | 0.85 |
| None | 30 | 4% | 4% | 6% | 10% | 0.72 | 0.81 |
| None | 60 | 7% | 6% | 8% | 4% | 0.66 | 0.71 |
| None | 90 | 4% | 8% | 4% | 5% | 0.68 | 0.74 |

"Its error" and "simple guess" are average errors in points, only for students who get a forecast.

What this shows:

- **False alarms are rare.** Without a link, one is claimed for 4–8% of students. With nothing to learn, a forecast is shown for 4–10%.
- **More days help.** The link with workload is found for 40% of students after 30 days and for 96% after 90 days, if stress follows the same day.
- **The forecast depends on the student.** It helps when stress follows the day before. When stress follows the same day, most of it cannot be known a day ahead, and the forecast is usually held back.
- **Many rises are missed.** About half of the strong rises are reported. The alerts, which look at the level and not at the change, are the safety net.
- A trend for "same day" and "day before" students is often real, because their workload changes over the weeks.

These numbers describe the method, **not real students**. Real data is messier, and only a study with volunteers could show how well this works.

The demo account shows one invented student who was **picked because every feature has something to show**. It says nothing about how often that happens.
