# Privacy

Check-ins say something about a person's health, so the project collects little and shows less.

| Rule | How |
|---|---|
| Collect only what is used | Five numbers a day. No diary text, because it could reveal people and events. |
| Private by default | Only the student sees check-ins and tasks in the app. There is no page for teachers or counsellors. |
| Consent | Campus averages count only students who ticked the box. It is off at first and can be taken back. |
| The ML service stays blind | It gets numbers and dates, never a name, email or user number. It stores nothing. |
| Leave at any time | Download everything as JSON, or delete the account with all its data. |

## Campus averages

An average can still give a person away, so these rules work together:

1. **At least 10 students** with 3 or more check-ins in the week. Otherwise the week stays empty.
2. **One value for each student**, their own average. Nobody can be seen because they check in more often.
3. **A finished week is stored once and never changes**, not even if it is empty. Otherwise someone could compare the numbers before and after a friend joins, and work out the friend's answers.
4. Averages are rounded to one decimal, and the number of students is rounded down to tens.

## What is not solved

- Someone who knows the answers of 9 out of 10 students could still estimate the tenth. Random noise (differential privacy) would prevent this, but it makes the averages of small groups nearly useless.
- Anyone can type any campus name and create several accounts. Nine false accounts could single out one student. **Before real use, campus emails must be verified.**
- The person who runs the server can read the database. Real use would need a legal basis, such as India's Digital Personal Data Protection Act, and a review by the college.
