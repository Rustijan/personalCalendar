# Personal Calendar & News: Project Specification

Status: draft for approval. No application code exists yet.
Facts about external services and versions were checked on 2026-12-18.

**Sources.** "Assignment" means `docs/assignment/01_ЛИЧНЫЙ_КАЛЕНДАРЬ.md.pdf`. "General rules" means `docs/assignment/СНАЧАЛА_ПРОЧИТАЙТЕ.md.pdf`. Both are mandatory. Anything labelled **Decision** is our choice, not something the assignment demands.

## 1. Goal

A single personal page built from tiles, like a news portal. It combines a profile, a calendar with habits, entertainment (daily message, horoscope, Tarot, dice) and real news. The news selection adapts to what the user does, and the page shows why.

The reviewers say they want to see how you think, use AI, work with data and verify the result. A small working core that you can explain is worth more than extra features.

## 2. Requirements

### 2.1 Functional (from the assignment)

| ID | Requirement | Done when |
|---|---|---|
| F1 | Profile with birth date and interests; age and zodiac sign are calculated | Both update after the birth date changes; neither is stored |
| F2 | Birth date is validated | A future, impossible or over-120-years date is rejected with a clear message, in the UI and the API |
| F3 | Calendar with day selection | Selecting a day updates every day-dependent tile |
| F4 | Habits: create, mark as done, view history | A mark belongs to the selected day; another day shows its own marks |
| F5 | Daily message (установка) and horoscope for the selected day | The same day and sign always give the same text |
| F6 | Tarot card selection | No card is visible until the user picks one |
| F7 | Virtual dice roll | No result is visible until the user rolls |
| F8 | Rules for repeating a draw or roll | The rule is written in the interface, next to the button |
| F9 | Real news with title, source and link | Every item opens the original article |
| F10 | News selection uses the profile and interests | Changing interests recalculates the order immediately |
| F11 | The reason for each choice is explained | Every article can show its score breakdown |
| F12 | Selection adapts to "interesting" / "not interesting" | Marking an article visibly changes the order |
| F13 | Adaptation can be viewed and reset | The user sees current topic weights and has a reset button |
| F14 | Everything persists after reload | Profile, habits, marks, draws, rolls, feedback and weights survive a reload |
| F15 | News source failure is reported | The user sees which source failed and when the data was last updated |
| F16 | Horoscope, Tarot and daily message are labelled as entertainment | The label is visible without hovering |

**Added by project decision** (not in the assignment):

| ID | Requirement | Done when |
|---|---|---|
| F17 | Registration with email and password | A new user gets an account and goes on to create a profile |
| F18 | Login and logout | Login survives a page reload; after logout, personal data cannot be opened |
| F19 | Each user has a separate profile and data | One user cannot read or change another user's data, even by calling the API directly |

### 2.2 Interface

- **The whole website is in Russian** (our decision: the target users are Russian speakers). See section 12.
- One coherent personal dashboard with clearly distinguishable tiles.
- Works on wide and narrow screens.
- Visible loading, empty and error states.
- The user understands what happened after every action (general rules).

### 2.3 Delivery (general rules)

- [ ] Link to the source repository, accessible to the reviewer
- [ ] Screenshots of the main screens
- [ ] README: how to run, how to check, data, logic, external services, known limitations
- [ ] README: adaptation signals, initial parameters, change rules, limits, where state is stored, how to reset it
- [ ] README: explanation of key code and design decisions
- [ ] Readable AI history: **your messages and the tool's answers**, with the order stated if there are several conversations, and a note on any missing parts
- [ ] No keys, passwords or personal data in the project **or in the AI history**
- [ ] If a key is needed: how to get it and where to put it
- [ ] For services that may be unavailable: sample data, and how to switch to real requests
- [ ] Optional: link to a running version

The AI history must include the earlier planning conversation that produced your roadmap, not only Claude Code sessions. Start saving it now.

## 3. Constraints

**Mandatory**

- The reviewer must not need a paid subscription.
- Invented news must never be presented as real.
- News failure must be shown, not hidden.
- Tarot and dice results appear only after a user action.

**Our own**

- One Spring Boot application, not microservices.
- Every feature must be explainable by you in an interview.
- Secrets only in environment variables; `.env` is ignored by Git, `.env.example` is committed.
- Article titles, short descriptions and links only. No copied full texts.

**Out of scope:** email confirmation, password recovery, login through Google or similar, user roles, notifications, native mobile apps, machine learning, automatic translation.

## 4. Changes to the original plan

The roadmap you brought is sound. Reading the PDFs suggests these changes:

| Original plan | Proposed | Why |
|---|---|---|
| GNews as the news source | Public Russian-language RSS feeds | GNews needs a key. Its free plan allows 100 requests a day and delays articles by 12 hours. RSS lets the reviewer run the project with no registration |
| Spring Security "if required" | Used: registration, login, logout | Each user needs separate data. The assignment does not ask for it; this is our decision |
| `CalendarEvent` entity | Optional, after the core | The assignment asks for a calendar **with habits**, not for events |
| `HabitCompletion.completed` boolean | A row exists = done | Two ways to say "not done" (no row, or `false`) invite bugs |
| `DailyQuote` table | Bundled texts, chosen by formula | The text can be recalculated for any day, so there is nothing to store |
| Adaptation weights not in the schema | `topic_weight` table | The general rules require saving the adaptation parameters |
| JUnit 5 | JUnit 6 | It is the version Spring Boot 4.2 manages; everyday test code is nearly the same |
| AI history in the last phase | From the first day | It is hard to reconstruct later |

## 5. Tools

| Tool | Version | Purpose | On your machine |
|---|---|---|---|
| Java | 25 LTS | Backend language | Installed |
| Maven | 3.9.x | Build | Installed (3.9.16) |
| Spring Boot | 4.2.x | REST API, validation, configuration | Added by the project |
| Spring Data JPA / Hibernate | managed by Boot | Database access | Added by the project |
| Spring Security | managed by Boot | Accounts, sessions, password hashing, CSRF protection | Added by the project |
| Flyway | managed by Boot | Versioned SQL schema | Added by the project |
| PostgreSQL | 18 | Storage | Through Docker |
| ROME | 2.2.x | RSS parsing | Added by the project |
| Node.js | 24 | Frontend tooling | Installed |
| React + TypeScript + Vite | current stable | Frontend | Added by the project |
| TanStack Query | 5.x | Server data, loading and error states | Added by the project |
| Tailwind CSS | 4.x | Styling | Added by the project |
| JUnit, Mockito, Testcontainers | managed by Boot | Backend tests | Added by the project |
| Vitest, React Testing Library | current stable | Frontend tests | Added by the project |
| Docker Compose | v5 | Run everything with one command | Installed, but **Docker Desktop was not running** |

**Why these choices**

- **Flyway instead of Hibernate creating tables:** the schema is designed first, reviewed as SQL and identical everywhere.
- **PostgreSQL in tests through Testcontainers, not H2:** tests use the same database as the application. Docker must be running.
- **TanStack Query:** changing interests or feedback simply marks the news list as outdated, and it reloads.

## 6. Architecture

```text
Browser: React + TypeScript
        |  REST / JSON, /api
Spring Boot: controller -> service -> repository
        |                     |
   PostgreSQL          NewsProvider (interface)
                        |-- RssNewsProvider   (default, real news)
                        `-- DemoNewsProvider  (labelled sample data)
```

- The backend owns all rules: age, zodiac, scoring, randomness. The frontend only displays results.
- The backend calls the news sources. Browsers would usually be blocked by CORS, and caching belongs in one place.
- Login uses a server-side session with an `HttpOnly`, `SameSite=Lax` cookie (`Secure` when served over HTTPS). **Why not JWT:** there is one backend and one browser client, logout takes effect at once, and JavaScript never handles a login token.
- The backend takes the user from the session. It never accepts a user or profile id from the browser.
- The selected day is kept in the page URL (`?date=2026-12-18`), so a reload keeps it.
- In development, Vite proxies `/api` to Spring Boot. In Docker, Nginx serves the frontend and proxies `/api`.

### Folder structure

Packages are grouped by feature, so everything about habits is in one place. A feature folder holds its controller, service, repository, entities and request/response classes.

Base Java package: `io.github.rustijan.personalcalendar`. It is built from your GitHub account, because you own no domain name.

```text
personalCalendar/
├── backend/                         Spring Boot application
│   └── src/
│       ├── main/java/io/github/rustijan/personalcalendar/
│       │   ├── account/             registration, login, logout, sessions
│       │   ├── profile/             profile, interests, age, zodiac
│       │   ├── habit/               habits and daily marks
│       │   ├── daily/               daily message and horoscope
│       │   ├── entertainment/       Tarot and dice
│       │   ├── news/                RSS loading, articles, source status
│       │   ├── personalization/     scoring, feedback, topic weights, reset
│       │   ├── system/              status check: backend and database (phase 1)
│       │   ├── topic/               news topics, shared by interests and news
│       │   └── common/
│       │       ├── config/          security, CORS, time
│       │       └── error/           error responses (ProblemDetail)
│       ├── main/resources/
│       │   ├── db/migration/        Flyway SQL migrations (V1__…, V2__…)
│       │   └── content/             Russian texts: messages, horoscopes, Tarot meanings
│       ├── test/java/…              tests, same packages as the code
│       └── test/resources/rss/      saved RSS samples for tests
├── frontend/                        React + TypeScript + Vite
│   ├── public/tarot/                Tarot card images
│   └── src/
│       ├── app/                     entry point, routes, page layout
│       ├── features/                auth, profile, calendar, habits, daily,
│       │                            entertainment, news, personalization,
│       │                            system (status tile, phase 1)
│       └── shared/
│           ├── api/                 HTTP client, CSRF handling
│           ├── ui/                  shared components: tile, button, states
│           └── lib/                 dates, Russian plurals
├── docs/
│   ├── PROJECT_SPEC.md              this file
│   ├── PHASE_1.md                   what phase 1 built, and why
│   ├── PHASE_2.md                   accounts and profile
│   ├── PHASE_3.md                   calendar and habits
│   ├── PHASE_4.md                   news
│   ├── PHASE_5.md                   personalization
│   ├── assignment/                  the two assignment PDFs
│   ├── screenshots/
│   └── ai-history/                  exported AI conversations, in order
├── docker-compose.yml               database, backend and frontend
├── .env.example                     settings you may change
├── .gitattributes                   line endings
├── .gitignore
└── README.md                        written in Russian, phase 7
```

Empty folders contain a `.gitkeep` file so Git keeps them. Delete it once the folder has real files.

## 7. Database

| Table | Columns | Rules |
|---|---|---|
| `user_account` | id PK, email, password_hash, created_at | Email unique, ignoring letter case |
| `profile` | id PK, user_id FK, name, birth_date, time_zone, created_at | user_id unique: one profile per account |
| `topic` | code PK, name, position | Filled by migration V1; position sets the display order |
| `profile_interest` | profile_id FK, topic_code FK | PK (profile_id, topic_code) |
| `habit` | id PK, profile_id FK, title, start_date, archived_on, created_at | Title 1–100 characters |
| `habit_completion` | habit_id FK, date, completed_at | PK (habit_id, date) |
| `tarot_draw` | id PK, profile_id FK, date, card_code, redraw_count, drawn_at | Unique (profile_id, date) |
| `dice_roll` | id PK, profile_id FK, date, result, reroll_count, rolled_at | Unique (profile_id, date); result 1–6 |
| `news_article` | id PK, external_id, source, topic_code FK, category, title, description, url, published_at, fetched_at | Unique (source, external_id) |
| `news_feedback` | profile_id FK, article_id FK, value, updated_at | PK (profile_id, article_id); value `LIKE` or `DISLIKE` |
| `topic_weight` | profile_id FK, topic_code FK, weight, updated_at | PK (profile_id, topic_code) |
| `news_source_status` | source PK, last_success_at, last_error_at, last_error | Used for F15 |

- **Dates:** a selected day is a `date`; a moment is `timestamptz`. Mixing them shifts marks to the wrong day.
- **"Today"** is calculated in the profile's time zone, taken from the browser.
- **Unique constraints** protect against double clicks, not only the Java code.
- **Ownership:** personal tables link to `profile`; `habit_completion` links through `habit`. Topics, news articles and source statuses are shared by all users.
- **Account and profile are separate tables:** login data stays apart from personal data, and the password hash is never returned by the API.
- **Cleanup:** articles not seen in a feed for 30 days are deleted, unless they have feedback.

## 8. Business rules

**Accounts**
- Registration needs a valid, unused email and a password of at least 8 characters (at most 72 bytes, the bcrypt limit).
- Passwords are stored only as bcrypt hashes and never written to logs.
- After registration the frontend logs the user in through the normal login, then opens profile setup. There is only one login path to secure and test.
- A failed login always says "Wrong email or password", without revealing which one was wrong.
- The session id changes at login. Logout destroys the session, and the frontend clears its cached data.
- Only registration, login and the CSRF token are available without login.
- Requesting another user's record returns 404, as if it did not exist.

**Profile**
- Birth date: not in the future, not more than 120 years ago.
- Age is the number of full years up to today, in the profile's time zone.
- Zodiac uses one fixed table of date ranges. Real boundaries shift slightly by year; the README mentions this.

**Habits**
- A habit is shown from its start date (default: today, may be in the past) until it is archived.
- Past days and today can be marked. Future days cannot, and the interface says why.
- "Delete" archives the habit, so earlier history remains.
- History shows completed days in the calendar and for each habit.

**Daily message and horoscope**
- Chosen from bundled texts by a stable formula: date for the message, date + sign for the horoscope.
- **Why not a horoscope API:** the user can select any day, and we found no service confirmed to offer both keyless access and any date.
- The interface says the texts are prepared in advance and are entertainment, not a prediction.

**Tarot and dice**
- One saved result per day for each.
- Tarot: the server shuffles the 22 Major Arcana, the user picks one of several face-down cards, and the server reveals the card at that position.
- Card names and meanings are our own Russian texts, bundled with the project.
- Card images: the 1909–1910 Rider–Waite–Smith deck from Wikimedia Commons. **No API or key is needed.**
  - All 22 Major Arcana exist as one matching SVG set: `File:RWS Tarot 00 Fool.svg` to `File:RWS Tarot 21 World.svg`.
  - Wikimedia marks every file "Public domain", artist Pamela Colman Smith.
  - The originals are 1.2–3.4 MB each, so we convert them to small WebP files and store those in the repository.
  - Each file's source page and licence are listed in `docs/ASSETS.md`.
  - Do not use scans of modern commercial editions; those may carry their own rights.
- Why not a Tarot API: `tarotapi.dev` works without a key, but returns English text and no images. Bundled cards also work offline.
- Dice: one six-sided die, rolled on the server.
- Returning to a day shows the saved result.
- "Draw again" / "Roll again" replaces the result and increases a visible counter.
- Interface text: *"One result is saved per day. Drawing again replaces it."*

## 9. News

### 9.1 Sources

| Source | Key | Finding | Use |
|---|---|---|---|
| Lenta.ru RSS | No | Responded; Russian; every article has a category | Default |
| Kommersant RSS | No | Responded; Russian; every article has a category | Default |
| TASS, RBC RSS | No | Responded; Russian; categories vary | Alternatives |
| The Guardian RSS | No | Responded; English; includes tags | Not used: the audience reads Russian |
| BBC RSS | No | Responded; English; no categories on items | Not used |
| Habr, RIA RSS | No | No connection from this machine | Not used |
| GNews | Yes | Free: 100 requests/day, 12-hour delay, non-commercial | Possible later addition |
| NewsAPI | Yes | Free: 100 requests/day, 24-hour delay, development only | Not used |

**Terms read on 2026-12-24: neither publisher mentions reusing its RSS feed, so this is not a permission. Ask them before publishing a live version. Details and our limits: `docs/PHASE_4.md`, section 3.**

### 9.2 Topics

Topics were chosen from the categories the two feeds actually contained on 2026-12-18.

| Topic in the interface | Lenta.ru categories | Kommersant categories |
|---|---|---|
| Технологии и медиа | Интернет и СМИ | Медиа и Телеком |
| Наука | Наука и техника | — |
| Экономика и бизнес | Экономика, Недвижимость | Экономики, Индустрии |
| Спорт | Спорт | Спорт |
| Культура | Культура | Культура |
| Путешествия | Путешествия | — |
| В мире | Мир, Бывший СССР | Мир |
| Общество | Россия, Моя страна, Среда обитания, Из жизни, Силовые структуры | Жизнь, Власть, Происшествия |
| Стиль жизни | Ценности, Забота о себе | Потребление |
| Авто | Авто | — |

This mapping is kept in a configuration file. Categories not listed are skipped. Each article gets **one** topic, which keeps the explanation simple.

Some topics had only a few articles in a feed (for example Авто: 3), so saved articles from previous days are ranked too.

### 9.3 Loading and failures

1. News is requested when the page asks for it and the saved copy is older than 15 minutes.
2. Each source is loaded separately with a timeout, so one failure does not block the other.
3. Articles are cleaned (HTML removed, only `http`/`https` links accepted), deduplicated and saved.

| Situation | What the user sees |
|---|---|
| All sources work | News and the update time |
| One source failed | News, plus a notice naming the failed source |
| All failed, saved news exists | Saved news marked "not updated since …" |
| All failed, nothing saved | Error message and a "Try again" button |
| Demo mode | A permanent "Demo data" banner |

Demo mode is turned on only with `NEWS_MODE=demo`. The application never switches to it by itself, because sample data could then be mistaken for live news. The sample is a saved set of real headlines with their sources, links and dates.

The news tile always shows current news, not news for the selected day. The interface says so.

## 10. Personalization

This is an explicit scoring formula, not a trained model. The general rules allow this.

```text
score = interest + learned topic weight + freshness + article feedback + age rule
```

| Signal | Initial value | Rule |
|---|---|---|
| Interest | +40 | The topic is in the user's interests |
| Learned topic weight | 0 | +10 per like, −15 per dislike in that topic; limited to −45…+30 |
| Freshness | 0…+20 | `round(20 × (1 − age in days / 3))`, never below 0 |
| Article feedback | 0 | −50 for the disliked article itself |
| Age rule | 0 | −30 for articles in the source categories «Силовые структуры» and «Происшествия» if the user is under 18 |

**What is ranked:** the newest 20 articles of every topic. Ranking only the newest articles overall would leave out small topics such as Авто.

**Why these numbers**
- A declared interest is stronger than any single reaction.
- Three dislikes (−45) outweigh an interest (+40), so behaviour can override an outdated setting.
- The limits prevent one topic from taking over permanently.
- Freshness covers 3 days: the feeds publish quickly, but less frequent topics still need time to be seen.
- The age rule is how the profile itself, not only interests, affects selection. Zodiac sign deliberately does not.

**Update rules**
- Changing or removing a mark recalculates the topic weight from all current feedback and saves it in the same transaction. Repeated clicks cannot add up.
- Changing interests keeps the learned weights.
- **Reset** deletes feedback and weights, and keeps interests, the profile and articles. It asks for confirmation.
- Equal scores: the newer article goes first, then by id.

**Example.** Interests: Technology and Science.

| Article | Before | After disliking *another* Technology article |
|---|---|---|
| A: Technology, 1 day old | 40 + 13 = **53** (1st) | 40 − 15 + 13 = **38** (2nd) |
| B: Science, 2 days old | 40 + 7 = **47** (2nd) | **47** (1st) |
| C: Business, new | **20** (3rd) | **20** (3rd) |

**What the user sees**
- On each article: "Why this article?" with every signal and its points.
- In a panel: interests, topic weights, number of likes and dislikes, and the reset button.
- After an action: a short message such as "Technology: 0 → −15. News order updated."

**Known limits:** one topic per article, no understanding of the text, and a possible narrowing of topics. Articles outside the user's interests remain in the list, only lower.

## 11. REST API

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/auth/csrf` | Get the CSRF token |
| POST | `/api/auth/register` | Create an account and log in |
| POST | `/api/auth/login` | Log in (form-encoded `email`, `password`; handled by Spring Security) |
| POST | `/api/auth/logout` | Log out |
| GET | `/api/auth/me` | Current user; 401 if not logged in |
| GET, PUT | `/api/profile` | Read, create or update the profile, including interests |
| GET | `/api/topics` | Available interests |
| GET | `/api/habits?date=` | Habits for a day, with marks |
| POST | `/api/habits` | Create a habit |
| PATCH, DELETE | `/api/habits/{id}` | Rename / archive |
| PUT, DELETE | `/api/habits/{id}/completions/{date}` | Mark / unmark a day |
| GET | `/api/habits/history?from=&to=` | History for the calendar |
| GET | `/api/daily/{date}` | Message, horoscope, and saved Tarot and dice results |
| POST | `/api/daily/{date}/tarot` | Draw or redraw; body contains the position |
| POST | `/api/daily/{date}/dice` | Roll or roll again |
| GET | `/api/news` | Ranked articles, explanations, source statuses |
| PUT, DELETE | `/api/news/{id}/feedback` | Set / remove a mark |
| GET, DELETE | `/api/personalization` | View / reset adaptation |

- `PUT` is used for marks because repeating the request must not change the result.
- Without a session, protected paths return 401 and the frontend opens the login page. Changing requests need a CSRF token.
- A taken email returns 409.
- Before the profile exists, `GET /api/profile` returns 404 and the frontend opens the first-time setup.
- Errors use the standard `ProblemDetail` format with field messages for validation.

## 12. Interface

**Language: Russian only**
- Every visible text is in Russian: buttons, hints, validation and server errors, empty states, horoscope, Tarot and news. No language switch in this version.
- The page declares `lang="ru"`. Dates and numbers use `ru-RU`, and the week starts on Monday.
- Plurals follow Russian rules: 1 день, 2 дня, 5 дней.
- Fonts must include Cyrillic.
- Interface texts live in one file per feature, not scattered through the code.
- Code, database names and API paths stay in English.

**Layout**

- **Before login:** separate registration and login pages with clear field errors.
- **Wide screen:** header with profile and logout; calendar and habits; daily message, horoscope, Tarot and dice; a large news area.
- **Narrow screen:** one column in the order calendar, habits, entertainment, news.
- The selected day is always visible, with a "Today" button.
- Keyboard access, visible focus, sufficient contrast, and respect for the reduced-motion setting.
- Design must be our own. Do not copy the Dribbble or Etsy images from the planning conversation. Tarot images come only from the source in section 8.

## 13. Testing

| Level | What is checked |
|---|---|
| Unit | Age on birthdays and 29 February; all zodiac boundaries; every scoring signal, limit and tie; stable daily texts |
| Integration (Testcontainers) | Migrations, unique constraints, habit marks by day, feedback → weight → order, reset |
| Security | Registration, duplicate email, wrong password, logout, 401 without login, missing CSRF token; **user B cannot read or change user A's data** for every personal endpoint |
| News provider | Saved RSS responses: valid, broken, empty, timeout, duplicate, unsafe link. **Tests never call real sites** |
| Frontend | Profile form errors; nothing shown before a draw; loading, empty and error states; changing the day |
| Manual | The assignment's scenario below, at about 375 px and 1440 px width |

**Accounts scenario (ours)**
1. Register, create a profile and add a habit; log out.
2. Register a second user: none of the first user's data is visible.
3. Log in as the first user again: everything is still there.

**Acceptance scenario (from "Как проверить")**
1. Add a habit, mark it, reload: it is still there.
2. Select another day: its marks are different.
3. Change interests: the order changes, with an explanation.
4. Mark an article: the order and topic weight change. Reset: they return.
5. Select a day, open the horoscope, draw a card, roll the die, reload: the results remain.
6. Break the news source address: a clear message appears.

## 14. Implementation phases

| Phase | Result | Depends on |
|---|---|---|
| 1. Foundation | React calls Spring Boot, which reads PostgreSQL; one command starts everything; first migration; AI history folder | — |
| 2. Accounts and profile | F17–F19, F1, F2 and the dashboard layout | 1 |
| 3. Calendar and habits | F3, F4 | 2 |
| 4. News | F9, F15, demo mode | 2 |
| 5. Personalization | F10–F13 | 2, 4 |
| 6. Entertainment | F5–F8, F16 | 2, 3 |
| 7. Finalization | Full scenario passes on a clean clone; README; screenshots; cleaned AI history | All |

F14 and F19 are checked in every phase. Optional work, such as calendar events or a live version, starts only after phase 7.

**A phase is done when** its tests pass, loading/empty/error states work, you can explain the code, and it is committed.

**Working with Claude Code:** one phase or smaller per request; review the diff before committing; ask "why" about anything you could not explain yourself; save the conversation.

## 15. Risks

| Risk | Response |
|---|---|
| A feed changes or is blocked in the reviewer's network | Two independent sources, saved news, demo mode |
| Feed categories are renamed or do not match our topics exactly | Mapping in configuration; limitation stated in the README |
| Newest versions (Spring Boot 4.2, TypeScript 7) have fewer examples online | Use official documentation; keep dependencies few |
| Docker is unavailable to the reviewer | README also describes a manual start with a local PostgreSQL |
| Dates shift because of time zones | `date` type, profile time zone, tests around midnight |
| Generated code you cannot explain | Small phases and review before each commit |
| One user's data leaks to another | Every query is limited to the logged-in user; two-user tests for every personal endpoint |
| Registration slows the reviewer down | Short form, no email confirmation, README steps for creating a test user |
| No limit on login attempts | Known limitation in the README; must be added before a public version |
| Secrets or personal data in the AI history | Search and clean before publishing |

## 16. Decisions to confirm

Work can start with the defaults.

| # | Question | Default |
|---|---|---|
| 1 | Interface language | **Decided:** Russian only |
| 2 | News sources | Lenta.ru + Kommersant, both in Russian |
| 3 | Login | **Decided:** registration, login and logout, with separate data per user |
| 4 | Calendar events | Not in the core version |
| 5 | Age rule for users under 18 | Included |
| 6 | README language | Russian |

Not stated in the assignment, so ask the company: **the deadline**, and whether the repository should be public or shared by invitation.
