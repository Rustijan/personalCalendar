# Phase 2: Accounts and profile

**Goal (spec, section 14):** registration, login and logout with separate data per user (F17–F19); a profile with birth date validation, calculated age and zodiac sign, and interests (F1, F2); the dashboard layout.

**Result:** done and checked on 2026-12-18. The «Профиль» tile is the first real feature.

---

## 1. What the user sees

```text
Open the site
   │
   ├─ not logged in ──────────> «Вход» / «Регистрация» (one screen, two tabs)
   │                                 │ register → logged in automatically
   │                                 ▼
   ├─ logged in, no profile ──> «Расскажите о себе»: name, birth date, interests
   │                                 │ save
   │                                 ▼
   └─ logged in with profile ─> Dashboard: «Профиль» tile + tiles of later phases
                                     │ «Изменить» → same form, in the tile
                                     │ «Выйти»    → back to «Вход»
```

The screen is chosen from the **server's answers** every time (`/api/auth/me`, then `/api/profile`), not from anything stored in the browser. That is why a reload always shows the right screen.

---

## 2. How login works

### 2.1 The session

1. The user sends email and password to `POST /api/auth/login`.
2. Spring Security finds the account (`AccountUserDetailsService`) and compares the password with the stored **bcrypt hash**.
3. On success the server creates a session and keeps the logged-in user in it. The browser gets only a random id in the cookie `SESSION_ID`.
4. Every later request carries that cookie; Spring Security finds the session and the user.
5. `POST /api/auth/logout` destroys the session. The old cookie is worthless afterwards.

| Cookie setting | Effect |
|---|---|
| `HttpOnly` | JavaScript cannot read the cookie, so injected script cannot steal the session |
| `SameSite=Lax` | The browser does not send it with requests started by other sites (forms, scripts) |
| `Secure` (via `COOKIE_SECURE=true`) | Only sent over HTTPS; off locally, because localhost uses HTTP |
| timeout `7d` | Logged out after 7 days without activity |

**Why a session and not JWT:** one backend and one browser client; logout works instantly because the server forgets the session; the login token never touches JavaScript. JWT pays off when many services must check a login without asking a central server, which this project does not have.

### 2.2 CSRF protection

**The attack:** a malicious site makes your browser send `POST /api/profile` to our site. The browser adds our session cookie automatically, so without protection the request would succeed.

**The defence ("double-submit cookie"):**
1. The server sets a second cookie, `XSRF-TOKEN`, which JavaScript **can** read.
2. For every changing request (POST, PUT, DELETE) our frontend copies it into the header `X-XSRF-TOKEN` (`shared/api/http.ts`).
3. The server accepts the request only if header and cookie match.

The other site can make the browser *send* our cookies, but cannot *read* them, so it cannot write the header. This is Spring Security's `csrf.spa()` mode, made for single-page apps. Before the first change, the frontend calls `GET /api/auth/csrf` if no token cookie exists yet. At login and logout the token is replaced.

### 2.3 Login answers with JSON, not redirects

Spring Security's built-in form login normally redirects to HTML pages. `SecurityConfig` replaces each piece:

| Situation | Default | Ours |
|---|---|---|
| Login succeeded | redirect | `200 {"email": "..."}` |
| Login failed | redirect to `/login?error` | `401` «Неверный email или пароль.» |
| Not logged in | redirect to login page | `401` «Войдите в аккаунт.» |
| CSRF token missing or old | HTML 403 page | `403` «Сессия устарела. Обновите страницу.» |
| Logged out | redirect | `204 No Content` |

A failed login gives **the same message for an unknown email and a wrong password**, so nobody can test which emails are registered.

### 2.4 Separate data per user (F19)

- Controllers get the user from `@AuthenticationPrincipal AccountPrincipal`, which Spring Security takes from the session.
- **No endpoint accepts a user or profile id from the browser.** `GET /api/profile` means "my profile". There is nothing to change in the URL to reach someone else's data.
- `ProfileRepository.findByAccountId(...)` is the only way profiles are looked up.
- Tested: user B gets 404 for a profile while only user A has one; each sees only their own after both save.

---

## 3. What was built, file by file

### 3.1 Database: `V2__create_account_and_profile.sql`

| Table | Key rules |
|---|---|
| `user_account` | `email` UNIQUE and must be lower case (CHECK); `password_hash` only |
| `profile` | `user_id` UNIQUE → exactly one profile per account; deleted with the account (`ON DELETE CASCADE`); name cannot be blank (CHECK) |
| `profile_interest` | primary key `(profile_id, topic_code)` → a topic cannot be chosen twice; `topic_code` must exist in `topic` |

Rules live in the database too, not only in Java, so even a bug or two simultaneous requests cannot store broken data. Flyway applied V2 on top of the Phase 1 database without touching existing data.

**Account and profile are separate:** login data and personal data have different jobs. Profile code never loads the password hash.

### 3.2 Backend

| Package | File | What it does |
|---|---|---|
| `account` | `UserAccount`, `UserAccountRepository` | JPA entity and queries for `user_account` |
| | `AccountPrincipal` | The logged-in user kept in the session: account id and email. `toString` hides the hash |
| | `AccountUserDetailsService` | Lets Spring Security find an account by email during login |
| | `AccountService` | Registration: normalises the email, checks the 72-byte bcrypt limit, rejects taken emails, hashes the password |
| | `AuthController` | `POST /register`, `GET /me`, `GET /csrf` |
| | `RegisterRequest` | Request body with validation messages in Russian; `toString` hides the password |
| | `EmailNormalizer` | One rule everywhere: trimmed, lower case |
| `profile` | `Profile`, `ProfileRepository` | Entity; interests as a `@ManyToMany` set of topics |
| | `BirthDateRules` | Pure functions: age on a given day, and validation (not future, not more than 120 years ago) |
| | `ZodiacSign` | Enum: 12 signs with Russian names, symbols and date ranges |
| | `ProfileService` | Validates with the user's own "today", saves, builds the response with age and zodiac |
| | `ProfileController` | `GET` and `PUT /api/profile` for the logged-in user |
| `topic` | `Topic`, `TopicRepository`, `TopicController` | `GET /api/topics` for the interests list |
| `common/config` | `SecurityConfig` | Everything in section 2 |
| `common/error` | `ApiException`, `GlobalExceptionHandler` | One error format for the whole API (3.3) |

### 3.3 One error format for everything

Every error is a ProblemDetail JSON with a Russian `detail`. Form errors also have `errors`, one message per field:

```json
{ "status": 400, "detail": "Проверьте поля формы.", "errors": { "birthDate": "Дата рождения не может быть в будущем." } }
```

The frontend shows `errors` under the matching fields and `detail` at the top of the form.

| Cause | Status |
|---|---|
| `@Valid` failed (empty name, short password, …) | 400 + `errors` |
| Rule in a service (future birth date, unknown topic) | 400 + `errors` |
| Broken JSON or impossible date such as `2000-02-31` | 400 |
| Email already registered | 409 + `errors.email` |
| Profile not filled in yet | 404 |
| Database unreachable | 503 |
| Anything unexpected | 500 with a general message; details only in the server log |

The database-unavailable handler moved here from Phase 1's status controller, so it now covers every endpoint.

### 3.4 Frontend

| File | What it does |
|---|---|
| `shared/api/http.ts` | `getJson`, `sendJson`, `sendForm`; adds the CSRF header; turns errors into `ApiError` with `fieldErrors` |
| `shared/ui/form.tsx` | `TextField` (label, input, error linked for screen readers), `Button` (with busy state), `FormError` |
| `shared/lib/plural.ts` | Russian plurals with `Intl.PluralRules`: 1 год, 2 года, 5 лет, 21 год |
| `shared/lib/dates.ts` | Calendar dates without time-zone shifts; Russian formatting; browser time zone |
| `features/auth/authApi.ts` | `useMe`, `useLogin`, `useRegister`, `useLogout`; `switchUser` removes the previous user's cached data |
| `features/auth/AuthPage.tsx` | Login and registration tabs; checks fields before sending |
| `features/profile/profileApi.ts` | `useProfile` (404 → "no profile yet"), `useSaveProfile`, `useTopics` |
| `features/profile/ProfileForm.tsx` | One form for first setup and editing; same rules as the backend |
| `features/profile/ProfileSetupPage.tsx` | First-time screen |
| `features/profile/ProfileTile.tsx` | Name, birth date, age, zodiac with its dates, interests, «Изменить» |
| `features/*/texts.ts` | All visible Russian texts of a feature in one file |
| `app/App.tsx` | Chooses login, setup or dashboard |
| `app/Dashboard.tsx` | Header with greeting and «Выйти»; tile grid |
| `main.tsx` | Any 401 from any request → back to the login screen (session expired) |

---

## 4. Key decisions, and why

| Decision | Why |
|---|---|
| Spring Security's form login instead of our own login code | Session-id change at login, CSRF token renewal and timing-safe password checks come built in; writing them by hand invites mistakes |
| Register, then call the normal login | One login path to secure and test |
| bcrypt through `DelegatingPasswordEncoder` | Hashes start with `{bcrypt}`, so the algorithm can be changed later without breaking old passwords |
| Reject passwords over 72 bytes | bcrypt ignores everything after byte 72; silently cutting a password would be worse. Cyrillic letters take 2 bytes each |
| Emails stored in lower case | `Anna@Mail.ru` and `anna@mail.ru` are one person |
| "Today" from the profile's time zone | A user in Bishkek at 01:00 on 1 January must not get "birth date in the future" because the server still thinks it is 31 December |
| A frozen `Clock` in tests | Tests pass on any day; "born 23 July 1990" is always 35 on test day 15 June 2026 |
| Rules checked twice: browser and server | The browser answers instantly; the server is the real protection, because requests can be sent without our page |
| Age and zodiac calculated, not stored | A stored age is wrong after the next birthday |

**Fixed zodiac table:** real boundaries shift by a day in some years. A fixed table is predictable and easy to test; this is stated as a known limitation.

**29 February:** in other years the age grows on 1 March (Java's `Period` rule). Tested.

---

## 5. Problems found while building, and fixes

| Problem | Cause | Fix |
|---|---|---|
| After a successful registration the page stayed on the login form | After login the code called `queryClient.clear()`, which also removed the "who is logged in" entry the screen was subscribed to; the new value went into a fresh entry nobody watched | `switchUser()` removes all other data and keeps that entry. A regression test now covers login → dashboard and logout → login |
| In tests, the CSRF cookie vanished after other tests ran | Spring Security's `csrf()` test helper permanently replaces the token store in the shared test application | Tests now fetch a real token from `/api/auth/csrf` and send it like the browser, which is also closer to reality |
| A test for "session id changes at login" failed | MockMvc's fake session never changes its id | Checked against the running application with curl instead (section 6) |

---

## 6. How it was checked

| Check | Result |
|---|---|
| Backend: 57 tests (24 zodiac boundaries and more, age and date rules, registration, login, logout, CSRF, 401s, profile validation, persistence, two-user isolation) against real PostgreSQL | Pass |
| Frontend: 31 tests (plurals, dates, form validation, server field errors, CSRF header, screen choice, login → dashboard, logout → login) | Pass |
| curl against the running app: logging in again gives a new session id; an old session cookie gets 401 after logout; the login answer renews the CSRF cookie; session cookie is `HttpOnly; SameSite=Lax` | Pass |
| Browser: register → setup; future birth date rejected in Russian; save → «36 лет», «♌ Лев (23 июля – 22 августа)»; edit interests → «Профиль сохранён.»; reload keeps everything | Pass |
| Browser: logout → login screen, also after reload; a second user sees an empty setup form, none of the first user's data | Pass |
| Database: passwords stored only as `{bcrypt}$2a$10…`; migrations 1 and 2 applied | Pass |
| Phone width (375 px) | Readable, one column |

---

## 7. Known limitations (for the README)

- Sessions live in the backend's memory: restarting the backend logs everyone out. Fix if needed: Spring Session with a database table.
- No limit on login attempts, no email confirmation, no password recovery.
- The date field's format (`дд.мм.гггг` or `mm/dd/yyyy`) follows the browser's language, not the page.

---

## 8. Questions you may be asked

- **Where is the password checked?** In Spring Security's `DaoAuthenticationProvider`: it loads the account through `AccountUserDetailsService` and calls `PasswordEncoder.matches(typed, storedHash)`.
- **Why can't a user read another profile?** The account id comes from the server-side session, never from the request, and every query filters by it.
- **What is session fixation?** An attacker plants a known session id in the victim's browser and waits for the victim to log in with it. Changing the id at login makes the planted id useless.
- **Why is `XSRF-TOKEN` readable by JavaScript but `SESSION_ID` is not?** Our JavaScript must copy the CSRF token into a header. The session id is never needed by JavaScript, so hiding it protects it from injected scripts.
- **Why `@ManyToMany` here?** A profile has many topics and a topic belongs to many profiles; `profile_interest` is the join table. Hibernate inserts and deletes its rows when the `interests` set changes.
- **Why `open-in-view: false`?** Lazy collections such as `interests` must be read inside the service's transaction. With it on, database queries could run while JSON is being written, which hides performance problems.

---

## 9. What phase 3 adds

Calendar navigation, habits (create, rename, archive), marks for a selected day, and history. The «Календарь и привычки» tile becomes real.
