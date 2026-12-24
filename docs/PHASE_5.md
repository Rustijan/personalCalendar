# Phase 5: Personalization

**Goal (spec, section 14):** the news order depends on the user (F10), learns from marks (F11), explains itself (F12, F13), and can be reset.

**Result:** done and checked on 2026-12-25. Every article has «Интересно» / «Не интересно» buttons and an answer to «Почему эта новость?». A new tile, «Подстройка новостей», shows what was learned and can delete it.

---

## 1. The formula

This is an open formula, not a trained model.

```text
score = interest + topic weight + freshness + mark on the article + age rule
```

| Signal | Points | When |
|---|---|---|
| Interest | +40 | The topic is chosen in the profile |
| Topic weight | −45 … +30 | +10 for every like and −15 for every dislike in the topic |
| Freshness | 0 … +20 | 20 when new, 13 after one day, 7 after two, 0 after three |
| Mark on the article | −50 | This article is marked «Не интересно» |
| Age rule | −30 | The user is under 18 and the category is «Силовые структуры» or «Происшествия» |

The highest score goes first. Equal scores: the newer article first.

**Example.** Interests: technology and science. The user dislikes *another* technology article:

| Article | Before | After |
|---|---|---|
| Technology, 1 day old | 40 + 13 = **53** (1st) | 40 − 15 + 13 = **38** (2nd) |
| Science, 2 days old | 40 + 7 = **47** (2nd) | **47** (1st) |
| Business, new | **20** (3rd) | **20** (3rd) |

`ScoringTest` and `PersonalizationIntegrationTest` check exactly this example.

---

## 2. What happens after a click

```text
Click «Не интересно»
   │
   ▼
PUT /api/news/{id}/feedback   {"value": "DISLIKE"}
   │
   ▼  one database transaction
1. lock this user's profile row
2. save the mark
3. count all marks of the user, by topic
4. calculate the weights again and save them
   │
   ▼
Answer: «Спорт», 0 → −15
   │
   ▼
The page shows the message and loads the news and the panel again
```

---

## 3. Database: migration V5

| Table | Purpose | Notes |
|---|---|---|
| `news_feedback` | Marks | Primary key (profile, article): only one mark per article is possible |
| `topic_weight` | Learned points | Primary key (profile, topic); a CHECK keeps the weight within −45 … +30 |

The cleanup of articles not seen for 30 days now skips marked ones, because the weights are calculated from them.

---

## 4. Files

**Backend (`personalization/`)**

| File | Job |
|---|---|
| `Scoring` | The formula. Pure functions, no database |
| `Score` | Points of one article, signal by signal |
| `Preferences` | What is known about the user: interests, weights, marks, under 18 or not |
| `PersonalizationStore` | SQL for marks and weights |
| `PersonalizationService` | Mark, unmark, overview, reset |
| `PersonalizationController` | `GET` and `DELETE /api/personalization` |

In `news/`, `NewsService` now sorts by score, and `NewsController` accepts marks. `news` uses `personalization`, never the other way round.

**Frontend:** `features/personalization/` (requests, the panel, texts) and `features/news/ArticleRow.tsx` (buttons and explanation).

### Decisions

- **The weight is calculated again from all marks**, not changed by +10 or −15 per click. Repeated clicks cannot add up, and removing a mark returns exactly the earlier value.
- **The profile row is locked during a change.** Two quick clicks would otherwise calculate at the same time and disturb each other. I removed the lock in a copy of the project to check this: only the test with simultaneous clicks failed.
- **The newest 20 articles of every topic are ranked**, not the newest 60 overall as in phase 4. On 2026-12-25 the database had 347 articles in «В мире» and 18 in «Авто». With the newest 60, a car fan would see almost no car news. It also means other topics always stay in the list, only lower.
- **The explanation is the calculation itself.** The backend sends the same numbers it sorted by, so the explanation cannot differ from the real order.
- **The message has «Отменить».** A disliked article moves far down, where its own button is hard to find.
- **A like gives the article itself no points.** The user has already seen it; the like is about the topic.

---

## 5. Problems found and fixed

| Problem | Fix |
|---|---|
| The panel appeared below the long news list, where nobody would find it. Seen only in the browser | Moved beside the news; on phones it is above the news |
| After «Отменить» and then a reset, the old message still said «−5 → +10» | The message is hidden when it no longer matches the current weight; regression test added |

---

## 6. How to check it yourself

1. In «Профиль», choose for example «Наука» and «Авто». Those topics move to the top.
2. Open «Почему эта новость?» and add up the points.
3. Click «Не интересно». The message shows the change, and the article moves down.
4. Look at «Подстройка новостей», then click «Сбросить подстройку». Marks and weights disappear; interests stay.

| Check | Result |
|---|---|
| Backend: 141 tests, 36 of them new (every signal and limit, ties, the example above, simultaneous clicks, two users, 18th birthday, reset, cleanup) | Pass |
| Frontend: 70 tests, 9 of them new (explanation, order, undo, reset, interests, errors, age rule) | Pass |
| In Docker with live news: interests, like, dislike, undo, reset | Pass |
| Marks remain after the backend restarts | Pass |
| Phone width (375 px): no sideways scrolling; the message stays visible while scrolling | Pass |

The age rule and the error message for an unsaved mark were checked by automated tests, not in the browser.

---

## 7. Known limitations (for the README)

- Each article has one topic, and the program does not understand its text. Disliking one football article lowers all sport.
- A user with one or two interests first sees up to 20 articles of each. Other topics come after them.
- If a publisher moves an article to another category, the weights follow at the user's next mark.
- Marks made in demo mode count in normal mode too, because they describe the same user.

---

## 8. Questions you may be asked

- **Is this artificial intelligence?** No. It is a formula with fixed numbers. Its advantage is that every position can be explained.
- **Why these numbers?** An interest (+40) is stronger than one reaction, but three dislikes (−45) outweigh it, so behaviour can correct an old setting. The limits stop one topic from taking over for good.
- **Why save the weights if they can be calculated from the marks?** The assignment's general rules ask for saved adaptation parameters, and reading the news then needs no counting.
- **What is `SELECT … FOR UPDATE`?** It locks a row until the transaction ends. A second change by the same user waits; other users are not affected.
- **Why `PUT` and not `POST`?** Sending the same mark twice must give the same result.
- **Can a user change someone else's marks?** No. The profile always comes from the session, never from the request. A test with two users checks it.
- **What does `row_number() OVER (PARTITION BY topic …)` do?** It numbers the articles separately inside each topic, so we can take the first 20 of each.

---

## 9. What phase 6 adds

The daily message and horoscope for the selected day, a Tarot card, and a dice roll.
