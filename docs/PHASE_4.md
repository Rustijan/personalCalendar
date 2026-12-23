# Phase 4: News

**Goal (spec, section 14):** real news with title, source and link (F9), a clear message when a source fails (F15), and a demo mode.

**Result:** done and checked on 2026-12-24. The «Новости» tile shows current headlines from Lenta.ru and Коммерсантъ. No key or registration is needed.

---

## 1. What happens when the page asks for news

```text
Browser ── GET /api/news ──> NewsService
                                │
                                ▼
                          NewsRefresher: is the saved news older than 15 minutes?
                                │ no ───────────────────────────────┐
                                │ yes                               │
                    ┌───────────┴───────────┐  at the same time     │
                    ▼                       ▼                       │
                Lenta.ru               Коммерсантъ                  │
                    │                       │                       │
        FeedClient: download, at most 8 seconds and 5 MB            │
        FeedParser: clean, check links, remove repeats              │
                    │                       │                       │
                    ▼                       ▼                       │
        NewsStore: save the articles, or save the failure           │
                    └───────────┬───────────┘                       │
                                ▼                                   ▼
                     newest 60 articles from PostgreSQL + state of each source
```

News always comes from **our database**. The publishers only fill it. That is why old news is still there when they fail.

---

## 2. Database: migration V4

| Table | Purpose | Notes |
|---|---|---|
| `news_article` | Saved headlines, shared by all users | Unique `(source, external_id)`: loading an article again updates its row, so corrected headlines are corrected here too |
| `news_source_status` | Latest success and latest failure of each source | `last_error` is empty when the latest attempt succeeded |

**Changes from the spec's first design:** the column `tags` became `category`, the source's own category. Each article has one, and the age rule in phase 5 needs it.

Articles that have not been seen in a feed for 30 days are deleted.

---

## 3. What the publishers allow

Their terms were read on 2026-12-24. **Neither says anything about using its RSS feed on another site**, so only their general rules are known:

| Publisher | General rule | Page |
|---|---|---|
| Lenta.ru | Up to 300 characters of text, naming the owner and source. Photos need consent. Automated collection from the site needs permission | `lenta.ru/legal/` |
| Коммерсантъ | Quoting up to 30% of a text, with author, source and link. Photos need permission | `kommersant.ru/copyright` |

What the project does: no images; title and description together are at most **300 characters**; every item names its source and links to the original.

**This is enough for a local demonstration, but it is not a permission.** Not everything can be met: the 30% limit cannot be checked, because we never see the full article, and the author's name is not shown. Before a public version, ask both publishers or choose other sources. Sources can be changed in `news-sources.yml` without changing code.

---

## 4. Files

**Backend (`news/`)**

| File | Job |
|---|---|
| `news-sources.yml` | Addresses, time limits, and which category belongs to which topic |
| `NewsProvider` | Interface: "give me the articles of this source" |
| `RssNewsProvider` | Real feeds (default) |
| `DemoNewsProvider` | 23 saved headlines from `content/demo-news.json` |
| `FeedClient` | Download with limits |
| `FeedParser` | RSS → clean articles |
| `NewsRefresher` | Decides what to load, loads sources in parallel |
| `NewsStore` | Writes articles and statuses |
| `NewsService`, `NewsController` | `GET /api/news` |

**Frontend (`features/news/`):** `newsApi.ts` (request), `NewsTile.tsx` (list, notices, demo banner), `texts.ts`.

### Decisions

- **An interface with two implementations.** The rest of the program does not know whether news is real or saved. Tests use a third, fake implementation, so they never call real sites.
- **Demo mode is only turned on by hand** (`NEWS_MODE=demo`) and shows a permanent banner. If the application switched to it by itself, old headlines could be mistaken for fresh ones. Demo rows have their own source codes, so they never mix with live news.
- **News is loaded when someone opens the page**, not by a timer. An unused application does not disturb the publishers.
- **One loading at a time.** If several users arrive together, the first request loads and the others wait for it (`synchronized`).
- **No database transaction while waiting for a publisher.** Otherwise slow sites could use up all database connections.
- **The answer is 200 even if a source fails.** The failure is part of the answer, together with the news that is available. An error code would hide that news.
- **After a failure we wait 30 seconds** before asking that source again, so repeated clicks do not flood it.

### Safety: a feed is foreign data

| Danger | Protection |
|---|---|
| HTML or scripts in the text | Tags are removed, and React shows text only as text |
| A link such as `javascript:…` | Only `http` and `https` links are accepted, in Java and again by a database CHECK |
| XML that reads files from our server (XXE) | ROME refuses documents with a DOCTYPE; covered by a test |
| A huge or endless answer | Limits of 5 MB and 8 seconds for the whole answer |

---

## 5. Problems found and fixed

| Problem | Cause | Fix |
|---|---|---|
| Kommersant answered 406 although all tests passed | Our `Accept` header listed only XML types; their server requires a general `*/*` as well | Added `*/*;q=0.1` and a regression test. Found only by running against the real feed |
| A screen reader would read the title and «(откроется в новой вкладке)» as one word | The space was inside the hidden text | Moved the space; found by a test |
| Backend tests could not start: "Unable to establish loopback connection" | On this PC, Java could not use its internal socket file under `AppData\Local\Temp` when started from the Claude app | Another folder for that file, see below. The project was not changed, and Docker is not affected |

If you see the last error in your own terminal, run the tests in the `backend` folder like this:

```powershell
.\mvnw test "-DargLine=-Djdk.net.unixdomain.tmpdir=$PWD\target"
```

---

## 6. How to check it yourself

**A source failure.** In `.env`, set `NEWS_LENTA_URL=https://lenta.ru/broken`, then run `docker compose up -d`. The backend restarts, so log in again. The message appears as soon as the saved news is older than 15 minutes.

**Demo mode.** Set `NEWS_MODE=demo` in the same way.

| Check | Result |
|---|---|
| Backend: 105 tests, 32 of them new (parsing, broken and empty feeds, unsafe links, XXE, time and size limits, 15-minute and 30-second rules, simultaneous users, one or all sources failing, recovery, cleanup) | Pass |
| Frontend: 61 tests, 7 of them new (list, link, failed source, all failed, retry, demo banner, «Показать ещё») | Pass |
| Real feeds in Docker: both sources loaded; longest title and description 300 characters | Pass |
| Both addresses broken: saved news stays, the message names both sources and the time of the last update | Pass |
| `NEWS_MODE=demo`: 23 headlines marked as demo; after switching back, live news without demo rows | Pass (API) |
| Phone width (375 px) | Pass, no sideways scrolling |

The demo banner and the "nothing saved" screen were checked by automated tests, not in the browser.

---

## 7. Known limitations (for the README)

- Articles in categories we do not map are skipped, for example Коммерсантъ «Новости». If a publisher renames its categories, the mapping must be updated.
- Lenta.ru often leaves descriptions empty (199 of 200 on 2026-12-24), so many items are only a title.
- Two newspapers writing about the same event appear as two items.
- The list is simply newest first, so «В мире» and «Общество» dominate. Phase 5 changes this.
- With several backend copies, each would load the news itself. This project runs one.

---

## 8. Questions you may be asked

- **Why RSS and not a news API?** No key, no daily limit, and the reviewer can start the project without registering anywhere.
- **Why does the backend load the feeds, not the browser?** Browsers block requests to other sites that do not allow them (CORS), and one saved copy serves all users.
- **What is `ON CONFLICT DO UPDATE`?** An "upsert": insert the row, or update it if the key already exists, in one safe step.
- **Why not `HttpRequest.timeout()`?** It stops counting when the headers arrive. A server that sends headers and then nothing would block us, so the whole answer is limited. A test covers this.
- **Why virtual threads?** Loading is almost only waiting. A virtual thread costs little while it waits.
- **Why is the `*/*` story interesting?** It shows that tests with a fake server prove our code, not the behaviour of the real one. Both checks are needed.

---

## 9. What phase 5 adds

Personal order: points for interests, freshness and your «интересно» / «не интересно» marks, an explanation for every article, and a reset button.
