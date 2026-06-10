# 🎨 AI Image Gallery & Object Detector (Lab 3 Homework)
**Mobile Development Lab 3 | S3T Smart Software System Team**

---

## 🌟 Overview
Welcome to the **Premium AI Image Gallery**! This application is an enhanced Android implementation of the Lab 3 Homework: **"Image Gallery with Object Detection using Pixabay API + ML Kit"**. 

It provides a stunning, obsidian-themed visual explorer that automatically analyzes downloaded images on-device using Google's ML Kit, caching the results locally for instant load times.

---

## 🚀 Key Visual & Functional Enhancements

Here is a summary of the premium features implemented to beautify the UI and expand the functionality:

| Feature | Description | Tech Details |
| :--- | :--- | :--- |
| 🔮 **Obsidian Lavender Theme** | Pitch black and dark lavender surfaces with electric neon teal accents for a high-end, cyberpunk visual design. | `colors.xml`, `themes.xml` |
| ⚡ **Offline Bookmarking (AI Cache v2)** | Users can save their favorite images locally. Favorited items are cached offline in Room and can be browsed instantly. | `FavoriteEntity`, `FavoriteDao` |
| 💖 **Double-Tap to Like** | Double-tapping any image in the grid triggers a smooth, scaling heart animation overlay and toggles bookmark status. | `GestureDetector`, `ViewPropertyAnimator` |
| 🔄 **Animated Shimmer Loaders** | Custom metallic linear gradient placeholders that shimmer while loading images, reducing perceived wait times. | `ShimmerDrawable` |
| 🖼 **Collapsing Parallax Details** | Details view features a folding parallax toolbar, floating action buttons, and neat info cards. | `CollapsingToolbarLayout` |
| 🔍 **Interactive Zoom & Pan** | The high-res detail image supports multi-touch pinch to zoom and translation panning gestures. | `ZoomableImageView` |
| 🔗 **Click-to-Search Tags** | Clicking on any AI-detected label or Pixabay tag instantly triggers a new search filter on the main screen. | `Intent.FLAG_ACTIVITY_CLEAR_TOP` |
| 📲 **System Integrations** | Native actions to **Share** image links, **Save** to Downloads via DownloadManager, and **Set Wallpaper** (Home/Lock). | `WallpaperManager`, `DownloadManager` |

---

## 🛠 Project Architecture

The codebase follows clean MVVM, Repository pattern, and Reactive Flow architecture:

```
com.lab3.imagegallery/
├── api/
│   ├── PixabayApiService.kt     ← Retrofit interface for pixabay.com API query
│   └── RetrofitClient.kt        ← Singleton Retrofit client configuration
├── model/
│   └── Models.kt                ← Core models (PixabayResponse, ImageItem, ProcessedImage)
├── analyzer/
│   └── ImageProcessor.kt        ← On-device ML Kit Image Labeling engine
├── database/
│   ├── AiCacheDao.kt            ← Room DAO managing object detection AI Cache
│   ├── FavoriteDao.kt           ← Room DAO managing user offline bookmarks (New!)
│   ├── FavoriteEntity.kt        ← Room Entity mapping bookmarked images (New!)
│   └── AppDatabase.kt           ← Single Room DB holder managing tables
├── paging/
│   ├── ImageGalleryPagingSource.kt ← Page-by-page Retrofit fetcher + AI cache
│   └── ImageRepository.kt       ← Data layer routing Remote vs. Local favorites
├── adapter/
│   ├── ImageGalleryAdapter.kt   ← PagingDataAdapter with double-tap & hearts
│   └── GalleryLoadStateAdapter.kt ← Retry/Loading footer controller
├── viewmodel/
│   └── GalleryViewModel.kt      ← Combines query + category + bookmarks Flow
└── ui/
    ├── MainActivity.kt          ← Grid main page, category tabs & filters
    ├── ImageDetailActivity.kt   ← Collapsing details, wallpaper, and save
    ├── ZoomableImageView.kt     ← Custom multi-touch scaling widget (New!)
    └── ShimmerDrawable.kt       ← Custom gradient shimmering drawable (New!)
```

---

## 🤖 How the Core AI Pipeline Works

### 1. Retrofit Fetch
The `ImageGalleryPagingSource` fetches the next page of `ImageItem`s from the Pixabay API based on search query/category.

### 2. AI Cache HIT Check (Room DB)
Before running the object labeler, the paging source checks `AiCacheDao` for the image ID.
- **Hit**: Reconstructs the `ProcessedImage` with cached labels (instant, offline).
- **Miss**: Downloads the smaller preview bitmap, feeds it to ML Kit, saves labels into Room database, and emits the processed image.

### 3. Smart Search & Debounce
User typing is monitored via `StateFlow` and debounced by **300ms** to avoid redundant network requests. As soon as the user pauses, a new query is submitted, auto-canceling previous loads via `flatMapLatest`.

---

## 🎨 Theme & Styling System

The application has been overhauled with a unified **Obsidian Lavender** design system:
- **Pitch Black Backgrounds** (`#030008`) for maximum contrast and battery savings.
- **Deep Lavender Cards** (`#1B142C`) with subtle borders (`#261B3D`) for a structured layout.
- **Electric Teal Accents** (`#00E5FF`) for status badges, tags, and progress highlights.
- **Neon Pink Hearts** (`#FF5252`) representing bookmarked states.

---

## 🚀 Setup Instructions

### 1. Get a Pixabay API Key
1. Register on [Pixabay](https://pixabay.com/)
2. Navigate to the [API Docs](https://pixabay.com/api/docs/) and copy your personal API key.

### 2. Configure Key in Project
Open `app/build.gradle` and set your key:
```groovy
buildConfigField "String", "PIXABAY_API_KEY", "\"YOUR_PIXABAY_API_KEY\""
```

### 3. Open & Run
1. Open Android Studio.
2. Select **File → Open** and choose the `Lab3_ImageGallery_23521352` folder.
3. Let Gradle sync dependencies.
4. Run the `'app'` configuration on a connected emulator or physical device.

---

## 📦 Key Libraries Used
- **ML Kit Image Labeling**: On-device object recognition (`com.google.mlkit:image-labeling`)
- **Paging 3**: Reactive pagination scrolling (`androidx.paging:paging-runtime-ktx`)
- **Retrofit & GSON**: REST client requests (`com.squareup.retrofit2`)
- **Room Database**: Offline caching & local bookmark SQL backend (`androidx.room`)
- **Coil**: Modern Kotlin-first image loading pipeline (`io.coil-kt:coil`)
- **Coroutines & Flow**: Async streams and Reactive ViewModels (`kotlinx.coroutines`)

---

*Made with 💜 for Mobile Development Lab 3 Homework.*
