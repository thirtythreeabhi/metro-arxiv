# MetroArxiv

An offline-first Android arXiv reader built with Jetpack Compose, Material 3, Room, WorkManager, and Jetpack PDF.

## Features

- **Offline-first abstract feed** — Syncs recent arXiv papers (`cs.AI` / `cs.LG` by default, or any custom category) into Room without ever deleting old abstracts.
- **Category browsing & pagination** — Filter by category, fetch new categories on demand (`+` chip), and tap **Load 30 more** to paginate past the latest 30 papers.
- **HTML & PDF reading** — Download HTML (with PDF fallback), PDF-only, or both. Open either format directly from the card or toggle inside the reader. Includes a Jetpack PDF viewer on API 31+ (with `PdfRenderer` fallback on API 28–30).
- **Watch later, Like, Dislike & Personal Notes** — Bookmark papers to **Saved**, react with Like/Dislike, and attach personal notes (editable from both the feed card and the reader).
- **Compact commute-friendly UI** — Collapsing top bar with popup **Aa** card text-size control (80%–160%, persisted), single slim category row, unified card action bar, and bottom navigation (`Feed`, `Saved`, `Liked`, `Disliked`).
- **Background Wi-Fi sync** — Schedules periodic unmetered-network syncing every 6 hours via `WorkManager`.

## Tech Stack

- Kotlin 2.0, Jetpack Compose & Material 3
- Room (with schema export & explicit migrations)
- WorkManager & OkHttp
- AndroidX PDF (`pdf-viewer-fragment`) + `PdfRenderer` fallback

## Build

Requires Android SDK (API 35) and JDK 17:

```bash
./gradlew :app:assembleDebug
```
