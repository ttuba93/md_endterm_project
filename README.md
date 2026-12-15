# MyShelf — your personal book tracker (Android)

**MyShelf** is a reading app for people who love books. Discover new books, keep your personal shelf
(read / reading / want to read), rate books, note whether you read a **paper book, an e-book or an audiobook**,
track your **reading sessions** with a timer and streak, and reach your **yearly reading goal**.
Your shelf works offline and syncs to the cloud when you sign in.

The design is inspired by modern book services: clean white screens, big covers, horizontal book shelves and a yellow accent.

Built with **Kotlin, Jetpack Compose, Material 3, MVVM + Repository, Room, Retrofit, Firebase, WorkManager**.
Final project — Mobile Development course, KBTU.

## Screenshots

Add your screenshots to the `screenshots/` folder with these names:

| Discover | Search | Book (catalog) |
|---|---|---|
| ![Discover](screenshots/discover.png) | ![Search](screenshots/search.png) | ![Catalog](screenshots/catalog.png) |

| My shelf | Book details | Edit book |
|---|---|---|
| ![Shelf](screenshots/shelf.png) | ![Details](screenshots/details.png) | ![Edit](screenshots/edit.png) |

| Reading session | Stats | Profile |
|---|---|---|
| ![Session](screenshots/session.png) | ![Stats](screenshots/stats.png) | ![Profile](screenshots/profile.png) |

| Sign in | Sign up | Guest profile |
|---|---|---|
| ![Sign in](screenshots/signin.png) | ![Sign up](screenshots/signup.png) | ![Guest](screenshots/guest.png) |

## Features

- **Discover**: trending books and genre shelves (fantasy, sci-fi, mystery, classics, romance) from Open Library,
  "Continue reading" row, pull-to-refresh, skeleton loading, offline cache.
- **Search**: search by title or author (debounced) or by genre. Previously opened searches work offline.
- **Book page**: cover, description, subjects. Add the book to the shelf as *Want to read*, *Reading* or *Already read*.
  The genre is detected automatically from the book subjects.
- **My shelf**: tabs (Reading / Want to read / Read), genre filter, progress bars, add books manually, edit, delete.
- **Book details**: change status, rate (1–5 stars), reading progress, favourite quote or note.
- **Reading sessions (authenticated)**: timer, pages read, streak of reading days.
- **Stats (authenticated)**: yearly goal ring, streak, hours and pages, last 7 days chart, average rating,
  paper vs e-book vs audio, favourite genres.
- **Profile (authenticated)**: profile loaded from the cloud, edit name and yearly goal, cloud sync status and "Sync now",
  daily reading reminder, log out.
- **Notifications**: goal progress after finishing a book, streak notification after a reading session,
  daily reminder (WorkManager).

## Guest and authenticated user

| | Guest | Authenticated |
|---|---|---|
| Discover, search, book pages (network + cache) | yes | yes |
| Personal shelf (add, edit, rate, delete) | yes, stored on the device | yes, synced to the cloud |
| Cloud backup and sync between devices | no | yes |
| Reading sessions and streak | no (sign-in prompt) | yes |
| Statistics and yearly goal | no (sign-in prompt) | yes |
| Profile from the server | no | yes |
| Reminders and goal notifications | no | yes |

When a guest signs in or creates an account, the books from the guest shelf are **merged into the account** and uploaded.
Restricted screens are protected on two levels: the UI shows a sign-in prompt, and the repositories do not save
sessions or sync data without an authenticated user. Authentication errors (wrong password, existing email,
weak password, no internet, etc.) are shown to the user.

## Network integration

- **Open Library API** (free, no key) with **Retrofit + Coroutines**: trending, search, subjects, work details, covers.
- **Firebase Authentication**: sign up, sign in, logout, password reset. The session is stored by Firebase
  and survives app restarts.
- **Cloud Firestore**: user profile (`users/{uid}`) and the synced shelf (`users/{uid}/books/{bookId}`).
- Loading, empty, success and error states on every screen, "Try again" buttons, readable error messages,
  request timeouts, HTTP 429 handling, retries with exponential backoff in WorkManager.
- Avoiding unnecessary requests: each catalog category is refreshed only if the cache is older than 6 hours or on manual refresh.

## Offline functionality and Room

- **Room database** (`myshelf.db`) with entities: `BookEntity`, `ReadingSessionEntity` (foreign key to the book,
  one book → many sessions, `@Relation` in `BookWithSessions`), `CatalogItemEntity`, `WorkDetailsEntity`, `UserProfileEntity`.
- DAOs return **Flow**, so the UI updates automatically when the database changes.
- **Offline features**: the whole shelf (add, edit, rate, delete) works without internet. Discover, search results,
  book descriptions and the profile that were loaded before are available offline.
- **Synchronization** (`SyncRepository`): local changes are marked `pendingSync`, uploaded when the network is available,
  then remote changes are pulled. Conflicts: last write wins (`updatedAt`). Deleted books are marked as deleted locally and removed from the cloud.
- **Migrations**: the schema is exported to `app/schemas`, destructive migration is **not** used; new versions are added
  as `Migration` objects in `MyShelfDatabase.kt` (`ALL_MIGRATIONS`).
- Data survives restarts (Room + DataStore for settings).

## Background tasks and notifications

- **WorkManager**
  - `SyncWorker`: runs when the network is connected (constraint) right after changes and every 6 hours;
    retries with exponential backoff up to 3 times, then fails.
  - `ReminderWorker`: periodic daily work at the time chosen by the user; shows a reminder only if there was no reading session today.
- **Notifications**: two channels (*Reading reminders*, *Reading progress*), runtime permission `POST_NOTIFICATIONS`
  (Android 13+) requested when the user enables reminders, graceful message if the permission is denied.
  Events: book finished → goal progress, first session of the day → streak.

## Architecture and technologies

```
domain/         models (Book, ReadingSession, UserProfile, AuthState ...)
data/local/     Room: entities, DAOs, database, mappers
data/remote/    Retrofit API + DTOs, Firebase Auth and Firestore data sources
data/repository/ Auth, Book, Catalog, ReadingSession, Profile, Sync repositories
work/           WorkManager scheduler and workers
notifications/  channels and notifications
ui/             Compose screens + ViewModels per feature, navigation, theme, reusable components
```

- **MVVM + Repository**: UI → ViewModel (StateFlow) → Repository → Room / Retrofit / Firebase.
- **DTO / Entity / Domain** models are separated (`DocDto`, `BookEntity`, `Book`).
- Manual dependency injection with `AppContainer` and a `ViewModelProvider.Factory`.
- `collectAsStateWithLifecycle`, `StateFlow`, `combine`, `flatMapLatest`, `debounce`, coroutines, `rememberSaveable`.
- Navigation Compose: bottom navigation with 4 tabs and 8 more screens (search, catalog book, book details, edit, session, sign in, sign up).
- Libraries: Compose BOM, Navigation, Room (KSP), Retrofit, OkHttp, Coil, Firebase Auth/Firestore, WorkManager, DataStore.

## Installation and configuration

1. Install **Android Studio** (Koala or newer), JDK 17, Android SDK 34.
2. Clone the repository and open the folder in Android Studio.
3. **Create your own Firebase project** (the Firebase config file is not stored in the repository for security):
   1. Open https://console.firebase.google.com and create a project.
   2. Add an Android app with package name `com.example.myshelf`.
   3. Download `app/google-services.json` and put it into the `app/` folder.
   4. In **Build → Authentication → Sign-in method** enable **Email/Password**.
   5. In **Build → Firestore Database** create a database (production mode) and in the **Rules** tab paste the content
      of `firestore.rules` from this repository, then publish.
4. Sync Gradle and press **Run ▶** (emulator or phone with Android 8.0+).
5. Open the app, create your own account on the **Profile** tab and start building your shelf.

No demo accounts or private keys are stored in this repository. The Open Library API needs no key.

## Limitations and ideas

- Reading sessions are stored on the device (they are not synced to the cloud yet).
- Covers and book data come from Open Library; not every book has a cover or a description.
#   m d _ e n d t e r m _ p r o j e c t  
 