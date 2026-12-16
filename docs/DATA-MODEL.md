# Upstream data model

Both upstream endpoints are read-only and return the same paging envelope. This page records what
the problem statement says and what **calling the live API on 2026-12-15** showed.

## Paging envelope (both endpoints)

```json
{ "page": 1, "per_page": 10, "total": 14, "total_pages": 2, "data": [ … ] }
```

| Field | Meaning |
|---|---|
| `page` | Current page, starting at 1 |
| `per_page` | Maximum records per page (10 in practice) |
| `total` | Total matching records |
| `total_pages` | Number of pages to request to get every record (`0` when nothing matches) |
| `data` | Records on this page |

Mapped by `client/common/PageResponse<T>`.

## `GET /api/article_users?username=<name>&page=<n>`

```json
{ "id": 6, "username": "WisNorCan", "about": "bayesian optimist", "submitted": 177,
  "updated_at": "2019-07-26T01:40:10.000Z", "submission_count": 42, "comment_count": 107,
  "created_at": 1497196382 }
```

We map `username` and `about` (`client/users/ArticleUser`). All other fields are ignored.

## `GET /api/articles?author=<name>&page=<n>`

```json
{ "title": null, "url": null, "author": "WisNorCan", "num_comments": 981, "story_id": null,
  "story_title": "Switch from Chrome to Firefox", "story_url": "https://…", "parent_id": null,
  "created_at": 1559232559 }
```

We map `title`, `story_title` and `author` (`client/articles/Article`). All other fields are ignored.

## What the live API showed

| # | Finding | Effect on the design |
|---|---|---|
| 1 | The username filter is an **exact** match (`colonel` returns nothing) and **case-insensitive** (`ColonelTCB` works) | We pass the author through unchanged |
| 2 | `article_users` returns 0 or 1 record | Zero records means the author is unknown: **404** |
| 3 | 5 of 15 users have `about: ""` (for example `saintamh`) | The "empty" rule must check `""` as well as `null` |
| 4 | `about` contains HTML such as `<p>` | Returned unchanged (ADR-006) |
| 5 | `coloneltcb` has 14 articles over 2 pages; one has `title: null` and a `story_title` | The main pagination and fallback scenario; expected result is 15 entries |
| 6 | `WisNorCan` has one article with `title: null` + `story_title`, and one with `title: ""` + `story_title: null` | Covers both the fallback and the skip rule |
| 7 | An unknown author returns `total_pages: 0` and `data: []` | No extra page requests |
| 8 | A page beyond `total_pages` returns `data: []` | Harmless; we stop at `total_pages` anyway |
| 9 | **With no `author` filter, `/api/articles` returns all 41 articles** | A blank author must be rejected (400) so it never reaches the upstream |
| 10 | Every article author has a matching `article_users` record, and vice versa | "Unknown author" can be decided from `article_users` alone |

## Expected outputs (used in tests)

| Author | Result |
|---|---|
| `coloneltcb` | 15 entries: `about`, then 14 titles (entry 12 comes from `story_title`) |
| `WisNorCan` | `["bayesian optimist", "Switch from Chrome to Firefox"]` |
| `saintamh` | `["Google Is Eating Our Mail", "Why I’m Suing the US Government"]` (empty `about` omitted) |
| `ghost` | `404` |
