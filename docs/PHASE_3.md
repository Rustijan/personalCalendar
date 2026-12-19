# Phase 3: Calendar and habits

**Goal (spec, section 14):** a calendar with day selection (F3), and habits that can be created, marked for a day and viewed as history (F4).

**Result:** done and checked on 2026-12-20. Three real tiles: «Календарь», «Привычки» and «История привычек».

---

## 1. What the user sees

```text
«Календарь»  ── click a day ──>  address becomes ?date=2026-12-17
     │                                      │
     │ arrows: another month,               ▼
     │ selected day stays          «Привычки»: the habits and marks of that day
     │                                      │ tick / untick, add, rename, delete
     ▼                                      ▼
«История привычек» <── same month ──  everything is loaded again after a change
```

- A filled dot under a day means all its habits were done; a ring means some were.
- On a future day the checkboxes are disabled and a message explains why.
- A new habit starts on the selected day by default (today, if that day is in the future).
- Deleting asks for confirmation and says that earlier marks are kept.

---

## 2. Database: migration V3

| Table | Columns | Notes |
|---|---|---|
| `habit` | id, profile_id, title, start_date, archived_on, created_at | `archived_on` is the **first day the habit is no longer shown**; empty while active |
| `habit_completion` | habit_id, date, completed_at | Primary key `(habit_id, date)` |

- **A row means "done".** There is no `completed` true/false column, because "not done" could then be stored in two ways: no row, or `false`.
- **The primary key prevents duplicates**, even if two identical requests arrive at once.
- **Deleting is archiving.** Really deleting the habit would also delete its history.

---

## 3. Backend

| Request | Purpose |
|---|---|
| `GET /api/habits?date=` | Habits shown on that day, with that day's marks |
| `POST /api/habits` | Create; `startDate` is optional (today) |
| `PATCH /api/habits/{id}` | Rename |
| `DELETE /api/habits/{id}` | Archive |
| `PUT`, `DELETE /api/habits/{id}/completions/{date}` | Mark, unmark |
| `GET /api/habits/history?from=&to=` | Totals per day and completed dates per habit; at most 366 days |

| File (`habit/`) | Job |
|---|---|
| `HabitController` | Addresses and status codes; takes the account id from the session |
| `HabitService` | All rules |
| `Habit` | `isActiveOn(date)` and `archive(today)`: the rule for when a habit is shown |
| `HabitCompletion` | The mark; its key is a small record `(habitId, date)` |
| `HabitRepository`, `HabitCompletionRepository` | Queries |
| `HabitDtos` | Request and response bodies |

Also changed: `ProfileService` gained `require(accountId)` and `today(profile)`, used by habits; `CalendarDates` limits dates to 1900–2100; a wrong date in an address now gets a Russian 400 answer.

### Decisions

- **PUT for marking.** Sending it twice gives the same result (idempotent), so a double click is harmless. The SQL is `INSERT … ON CONFLICT DO NOTHING`.
- **"Today" comes from the profile's time zone**, not from the server. At 02:13 on 20 December in Bishkek, the server's UTC date was still the 19th. With the server's date, the user could not have marked their own today.
- **The server checks every rule again.** Disabled checkboxes are only convenience; a request can be sent without our page.
- **Another user's habit gives 404, not 403**, so nobody learns that it exists.
- **History uses two queries** for habits and marks, however many habits there are, instead of one query per habit.

---

## 4. Frontend

| File | Job |
|---|---|
| `features/calendar/selectedDay.ts` | `useSelectedDay`: reads and writes `?date=` |
| `features/calendar/month.ts` | Month calculations: length, Monday start, Russian name |
| `features/calendar/CalendarTile.tsx` | The month grid |
| `features/habits/habitsApi.ts` | All requests |
| `features/habits/HabitsTile.tsx` | List, add, rename, delete |
| `features/habits/HabitHistoryTile.tsx` | One square per day for each habit |

- **The day is in the address**, so a reload keeps it and Back returns to the previous day. Today has no parameter, so a bookmark always opens the current day. An invalid date such as `2026-02-31` is ignored and today is shown.
- **No router library:** there is one page and one parameter, and the browser's History API is enough.
- **The day is part of the cache key** (`['habits', 'day', '2026-12-17']`), so marks of one day cannot appear on another.
- **After any change all habit data is loaded again.** The day list, the dots and the history always agree. It costs two small requests.
- **Every day is a real button** with a label such as «17 декабря, выполнено 1 из 1», so keyboard and screen reader users get the same information.

---

## 5. Problem found and fixed

| Problem | Cause | Fix |
|---|---|---|
| Returning to an earlier day could show a month browsed before | The browsed month was remembered per day and not replaced when another day was selected | Selecting a day now also stores its month. Found by reading the code; a regression test covers it |

---

## 6. How it was checked

| Check | Result |
|---|---|
| Backend: 73 tests, 16 of them new (marks per day, repeated requests, future days, time zone, archive, history, validation, two users on every habit endpoint) against real PostgreSQL | Pass |
| Frontend: 54 tests, 23 of them new (month calculations, invalid dates, marks, reload, future day, add, rename, delete, history) | Pass |
| Migration 3 applied to the database that already held phase 2 data | Pass |
| Browser: add a habit from 17 December, mark the 17th, the 18th stays unmarked, reload keeps day and mark, 22 December is disabled with a reason, Back works | Pass |
| Browser: delete → gone today, still on 17 December as «удалена», still in the history | Pass |
| Phone width (375 px): calendar, then habits; no sideways scrolling | Pass |

Renaming and unmarking were checked by the automated tests, not by hand in the browser.

---

## 7. Known limitations (for the README)

- Habits are daily; there are no schedules such as "Monday and Wednesday".
- A habit's start date cannot be changed after it is created.
- A deleted habit cannot be restored. A mark made on the day of deletion is no longer shown.
- If the page stays open past midnight, "today" changes at the next click or reload.

---

## 8. Questions you may be asked

- **How do you keep marks of different days apart?** The date is part of the primary key in the database, part of the address in the API, and part of the cache key in the frontend.
- **What happens with two identical requests at the same moment?** Both try to insert the same key. PostgreSQL accepts one; `ON CONFLICT DO NOTHING` makes the other finish without an error.
- **Why is there no `save()` in `rename`?** The habit was loaded inside a transaction, so Hibernate tracks it and writes the change at commit ("dirty checking").
- **Why `@Modifying` on some queries?** Spring Data treats `@Query` as a SELECT by default. `@Modifying` says it changes data.
- **Why `LocalDate` for the day and `Instant` for `completed_at`?** A calendar day has no time or zone. The moment of pressing the button is a point in time.
- **Why does the calendar not count totals itself?** The rule for which habits exist on a day lives in one place, the backend.

---

## 9. What phase 4 adds

Real news from RSS sources: loading, cleaning, removing duplicates, topics, and a clear state when a source is unavailable.
