# Lab 3 Homework - Image Gallery with Object Detection
**Mobile Development Lab 3 | S3T Smart Software System Team**

## Overview
This Android application fulfills the **Homework** from Lab3:
> "Image Gallery with Object Detection using Pixabay API + ML Kit"

### Requirements implemented from Lab3 (Slides 40–43):
- ✅ **Data classes**: `PixabayResponse`, `ImageItem`, `ProcessedImage` (Slide 41 hint)
- ✅ **Image Processor** using ML Kit Image Labeling (Slide 41)
- ✅ **Paging Source** with AI Cache integration (Slide 42)
- ✅ **ViewModel**: StateFlow + debounce + cachedIn (Slide 43)
- ✅ **Adapter**: PagingDataAdapter + ViewHolder pattern (Slide 43)
- ✅ **Smart Search**: Real-time with 300ms debounce (Slide 43)
- ✅ **AI Cache**: Room database caches ML Kit results (Slide 43)

---

## Architecture

```
com.lab3.imagegallery/
├── api/
│   ├── PixabayApiService.kt     ← Retrofit interface for pixabay.com/api
│   └── RetrofitClient.kt        ← Singleton Retrofit (Kotlin object)
├── model/
│   └── Models.kt                ← PixabayResponse, ImageItem, ProcessedImage
├── analyzer/
│   └── ImageProcessor.kt        ← ML Kit Image Labeling (Slide 41)
├── database/
│   ├── AiCacheDao.kt            ← Room DAO for AI Cache (Slide 43)
│   └── AppDatabase.kt           ← Room Database singleton
├── paging/
│   ├── ImageGalleryPagingSource.kt ← PagingSource + AI Cache (Slide 42)
│   └── ImageRepository.kt       ← Creates Pager instances
├── adapter/
│   ├── ImageGalleryAdapter.kt   ← PagingDataAdapter + ViewHolder
│   └── GalleryLoadStateAdapter.kt ← Loading/Error footer
├── viewmodel/
│   └── GalleryViewModel.kt      ← StateFlow + Smart Search (Slide 43)
└── ui/
    ├── MainActivity.kt          ← Grid gallery + search + categories
    └── ImageDetailActivity.kt   ← Full image + ML Kit labels
```

---

## Key Lab3 Homework Concepts

### Data Classes (Slide 41)
```kotlin
// PixabayResponse: wraps API response
data class PixabayResponse(val total: Int, val totalHits: Int, val hits: List<ImageItem>)

// ImageItem: single image from Pixabay
@Parcelize
data class ImageItem(val id: Long, val webformatUrl: String, val tags: String, ...)

// ProcessedImage: ImageItem + ML Kit results
data class ProcessedImage(
    val imageItem: ImageItem,
    val detectedLabels: List<String>,  // ML Kit labels
    val dominantLabel: String,          // Top detected object
    val confidence: Float,
    val isProcessed: Boolean
)
```

### Image Processor — ML Kit (Slide 41)
```kotlin
class ImageProcessor(context: Context) {
    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder().setConfidenceThreshold(0.65f).build()
    )

    suspend fun processImage(imageItem: ImageItem): ProcessedImage {
        val bitmap = downloadBitmap(imageItem.previewUrl)
        val labels = runImageLabeler(bitmap)  // suspend + ML Kit callback
        return ProcessedImage(imageItem, labels.map { it.first }, ...)
    }
}
```

### Paging Source with AI Cache (Slide 42)
```kotlin
class ImageGalleryPagingSource(...) : PagingSource<Int, ProcessedImage>() {
    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, ProcessedImage> {
        val response = apiService.searchImages(apiKey, query, page = params.key ?: 1)
        val processedImages = processWithCache(response.hits)  // check cache first!
        return LoadResult.Page(processedImages, prevKey, nextKey)
    }

    private suspend fun processWithCache(images: List<ImageItem>): List<ProcessedImage> {
        return images.map { item ->
            val cached = aiCacheDao.getCacheByImageId(item.id)
            if (cached != null) {
                // Cache HIT → instant result, no ML Kit needed
                ProcessedImage(item, cached.detectedLabels.split(","), ...)
            } else {
                // Cache MISS → run ML Kit → save to Room
                val processed = imageProcessor.processImage(item)
                aiCacheDao.insertCache(AiCacheEntity(item.id, ...))
                processed
            }
        }
    }
}
```

### Smart Search (Slide 43)
```kotlin
// ViewModel: debounce + flatMapLatest = Smart Search
val images: Flow<PagingData<ProcessedImage>> =
    combine(_searchQuery, _selectedCategory) { q, c -> Pair(q, c) }
    .debounce(300L)          // Wait 300ms after last keystroke
    .distinctUntilChanged()
    .flatMapLatest { (query, category) ->
        repository.searchImages(query, category)  // auto-cancels previous
    }
    .cachedIn(viewModelScope)
```

---

## Setup Instructions

### 1. Get Pixabay API Key
1. Go to [https://pixabay.com/api/docs/](https://pixabay.com/api/docs/)
2. Register for a free account
3. Copy your API key

### 2. Configure API Key
Open `app/build.gradle`:
```gradle
buildConfigField "String", "PIXABAY_API_KEY", "\"YOUR_ACTUAL_PIXABAY_KEY\""
```

### 3. Open in Android Studio
```
File → Open → Select Lab3_ImageGallery folder
Run → Run 'app'
```

---

## Features

| Feature | Tech Used |
|---|---|
| **Image Grid Gallery** | RecyclerView (GridLayoutManager 2 columns) |
| **Infinite Scroll** | Paging 3 (PagingSource) |
| **Object Detection** | ML Kit Image Labeling (on-device, no internet) |
| **AI Cache** | Room Database (avoids re-processing same images) |
| **Smart Search** | StateFlow + debounce(300ms) + flatMapLatest |
| **Category Filter** | 12 Pixabay categories via ChipGroup |
| **Image Loading** | Coil (as shown in Lab3) |
| **Pull-to-Refresh** | SwipeRefreshLayout |
| **Detail View** | Full-res image + ML Kit labels as chips |

---

## Key Dependencies (Slide 40)

```gradle
// Object Detection
implementation 'com.google.mlkit:image-labeling:17.0.7'

// Paging 3
implementation 'androidx.paging:paging-runtime-ktx:3.2.1'

// Retrofit + Gson
implementation 'com.squareup.retrofit2:retrofit:2.9.0'
implementation 'com.squareup.retrofit2:converter-gson:2.9.0'

// Room (AI Cache)
implementation 'androidx.room:room-runtime:2.6.1'
implementation 'androidx.room:room-ktx:2.6.1'
ksp 'androidx.room:room-compiler:2.6.1'

// Coil (image loading)
implementation 'io.coil-kt:coil:2.5.0'

// Kotlin Coroutines
implementation 'org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3'
```

---

## API Reference: Pixabay

| Parameter | Description |
|---|---|
| `key` | Your API key |
| `q` | Search query |
| `image_type` | photo / illustration / vector / all |
| `category` | animals, nature, fashion, science, etc. |
| `per_page` | 3–200 (default 20) |
| `page` | Page number (starts at 1) |
| `safesearch` | true/false |

> [!NOTE]
> Free Pixabay API: 100 requests/min, rate limited. The `webformatURL` field requires attribution.
