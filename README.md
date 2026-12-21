## Kotlinlang Libraries

![Maven Central Version](https://img.shields.io/maven-central/v/tech.kotlinlang/permission?style=for-the-badge&logo=jetpackcompose&logoColor=FFFFFF)

### Compose Multiplatform libraries for Android, iOS and Web

A set of small Kotlin Multiplatform libraries for Compose Multiplatform apps: permissions, camera, QR codes, images, PDFs, geocoding and UI components. Each library is published separately under the `tech.kotlinlang` group, so add only what you need. All libraries share one version.

| Library     | Artifact                         | Android | iOS | Web (wasmJs) | What it does                                      |
|-------------|----------------------------------|---------|-----|--------------|---------------------------------------------------|
| Permission  | `tech.kotlinlang:permission`     | ✅       | ✅   | ✅            | Check and request permissions, fetch location     |
| Camera      | `tech.kotlinlang:camera`         | ✅       | ✅   | ✅            | Camera preview, flash, image capture and analysis |
| Camera QR   | `tech.kotlinlang:camera.qr`      | ✅       | ✅   | ✅            | Scan QR codes from the camera preview             |
| QR Code     | `tech.kotlinlang:qrcode`         | ✅       | ✅   | ✅            | Generate and draw QR codes                        |
| UI          | `tech.kotlinlang:ui`             | ✅       | ✅   | ✅            | `AmountText` and `QuantityChanger` components     |
| Image       | `tech.kotlinlang:image`          | ✅       | ✅   | ✅            | Load and show images from a URL                   |
| PDF Viewer  | `tech.kotlinlang:pdfviewer`      | ✅       | ✅   | ✅            | Load and show PDFs from a URL                     |
| Geocoder    | `tech.kotlinlang:geocoder`       | ✅       | ✅   | ❌            | Reverse geocode coordinates to city, state, country |

## Installation

Add the libraries you need to `commonMain` in your `build.gradle.kts`. Replace `<version>` with the latest version from the badge above.

```kotlin
commonMain.dependencies {
    implementation("tech.kotlinlang:permission:<version>")
    implementation("tech.kotlinlang:camera:<version>")
    implementation("tech.kotlinlang:camera.qr:<version>")
    implementation("tech.kotlinlang:qrcode:<version>")
    implementation("tech.kotlinlang:ui:<version>")
    implementation("tech.kotlinlang:image:<version>")
    implementation("tech.kotlinlang:pdfviewer:<version>")
    implementation("tech.kotlinlang:geocoder:<version>")
}
```

## Permission

Check and request location, notification and camera permissions, and fetch the last known location, with one API on every platform.

1. Add the Permission dependency to your project's `build.gradle.kts` file.

    ```kotlin
    commonMain.dependencies {
      implementation("tech.kotlinlang:permission:<version>")
    }
    ```

2. Add below permission in `AndroidManifest.xml` for Android.
    ```xml
    <!--    For location permission-->
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
   
    <!--    For notification permission-->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
   
    <!--    For camera permission-->
    <uses-permission android:name="android.permission.CAMERA" />
    ```

3. Add below message in `info.plist` for iOS.

    ```xml
    <!--    For location permission-->
    <key>NSLocationWhenInUseUsageDescription</key>
    <string>Allow $(PRODUCT_NAME) to determine your location</string>

    <!--    For camera permission-->
    <key>NSCameraUsageDescription</key>
    <string>Allow $(PRODUCT_NAME) to access your camera</string>
    ```
4. Add below in `MainActivity` for `androidMain` to initialize permission manager in Android.

   ```kotlin
   override fun onCreate(savedInstanceState: Bundle?) {
       super.onCreate(savedInstanceState)
       PermissionInitiation.setActivity(this) // Initialize here
       setContent {
           // ...
       }
   }
   ```

5. Use `getPermissionHelper` extension function from `commonMain` which helps to create new instance for permission helper class.

    ```kotlin
    // Permission Helper to request permission
    val permissionHelper = HelperHolder.getPermissionHelperInstance()

    // Location Helper to request permission to fetch location
    val locationHelper = HelperHolder.getLocationHelperInstance()
    ```

6. Use `permissionHelper` instance to check permission state or request permission. Both functions are suspended, use `Dispatcher.Main` for access permissions. Also you can use `locationHelper` to fetch location updates.

    ```kotlin
    // Use permission object, Permission.Location, Permission.Notification, Permission.Camera
    val permission = Permission.Location
   
    val checkPermissionResult = permissionHelper.checkIsPermissionGranted(permission)

    // Request Permission
    val requestPermissionResult = permissionHelper.requestForPermission(permission)

    // Fetch Last known location
    val locationRequestResult = locationHelper.fetchLastKnownLocation()
    ```

### Permission Results

#### List of Location Permission Result States

| S. No. | Location Permission Result                   | Description                                                                                                                             |
|--------|----------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------|
| 1      | LocationPermissionResult.Denied              | Location Permission is Denied by user. But developer can request again for permission.                                                  |
| 2      | LocationPermissionResult.NotAllowed          | Location Permission is Denied by user. Developer cannot request again for permission. Developer have to navigate user to settings page. |
| 3      | LocationPermissionResult.Granted.Precise     | Precise Location Permission is Granted by user                                                                                          |
| 4      | LocationPermissionResult.Granted.Approximate | Approximate Location Permission is Granted by user                                                                                      |

#### List of Notification Permission Result States
| S. No. | Notification Permission Result          | Description                                                                                                                                 |
|--------|-----------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------|
| 1      | NotificationPermissionResult.Denied     | Notification Permission is Denied by user. But developer can request again for permission.                                                  |
| 2      | NotificationPermissionResult.NotAllowed | Notification Permission is Denied by user. Developer cannot request again for permission. Developer have to navigate user to settings page. |
| 3      | NotificationPermissionResult.Granted    | Notification Permission is Granted by user. Now notification can be send to device.                                                         |

#### List of Camera Permission Result States
| S. No. | Camera Permission Result          | Description                                                                                                                           |
|--------|-----------------------------------|---------------------------------------------------------------------------------------------------------------------------------------|
| 1      | CameraPermissionResult.Denied     | Camera Permission is Denied by user. But developer can request again for permission.                                                  |
| 2      | CameraPermissionResult.NotAllowed | Camera Permission is Denied by user. Developer cannot request again for permission. Developer have to navigate user to settings page. |
| 3      | CameraPermissionResult.Granted    | Camera Permission is Granted by user. Now Developer can access camera.                                                                |

#### List of Location Request Result States
| S. No. | Location Request Result                 | Description                                                                               |
|--------|-----------------------------------------|-------------------------------------------------------------------------------------------|
| 1      | LocationRequestResult.LocationData      | Provides you latitude and longitude for you current location                              |
| 2      | LocationRequestResult.PermissionFailure | This returns when location permission is not granted location                             |
| 3      | CameraPermissionResult.Granted          | This returns when device is not fetched location from very long time or any failure occur |

## Camera

Show a camera preview, toggle the flash, capture an image and analyse frames. Needs the camera permission from the [Permission](#permission) library.

```kotlin
val cameraHelper = remember { getCameraHelper() }

// Preview with a frame analyser. Pass EmptyImageAnalyserHolder.getInstance() when you don't need one.
cameraHelper.CameraContent(
    modifier = Modifier.fillMaxSize(),
    imageAnalyser = imageAnalyser,
)

cameraHelper.enableFlash(switchOn = true)

// Suspend function, returns an ImageBitmap
val image = cameraHelper.captureImage()
```

## Camera QR

Scan QR codes from the camera preview. Use it with the [Camera](#camera) library.

```kotlin
val qrCodeImageAnalyser = remember { QrCodeImageAnalyserHolder.getInstance() }

LaunchedEffect(Unit) {
    qrCodeImageAnalyser.setListener { scannedText ->
        // Use the scanned text
    }
}

cameraHelper.CameraContent(
    modifier = Modifier.fillMaxSize(),
    imageAnalyser = qrCodeImageAnalyser,
)
```

On Web the analyser is a placeholder and does not scan yet.

## QR Code

Generate and draw QR codes in common code. The encoder is pure Kotlin, so there is no platform setup.

```kotlin
// Draw. The code fills the smaller side of the given space, without a quiet zone.
QrCode(
    modifier = Modifier.size(160.dp),
    data = "https://kotlinlang.tech",
    color = Color.Black,
    backgroundColor = Color.White,
    errorCorrection = QrErrorCorrection.Low,
)

// Or read the module grid to draw it yourself
val matrix = QrCodeMatrix.encode("https://kotlinlang.tech", QrErrorCorrection.Medium)
val isDark = matrix.isDark(x = 0, y = 0)
```

| Error Correction             | Recovers      |
|------------------------------|---------------|
| `QrErrorCorrection.Low`      | About 7%      |
| `QrErrorCorrection.Medium`   | About 15%     |
| `QrErrorCorrection.Quartile` | About 25%     |
| `QrErrorCorrection.High`     | About 30%     |

`QrCodeMatrix.encode` picks the smallest QR version that fits and throws `IllegalArgumentException` when the data is too long for version 40.

## UI

### AmountText

Shows an amount with a currency symbol and Indian digit grouping, with smaller symbol and decimals. Changes animate up or down.

```kotlin
AmountText(
    amount = 1234.5,
    style = LocalTextStyle.current.copy(fontSize = 20.sp),
)

// Change the defaults for a subtree
CompositionLocalProvider(
    AmountTextConfigLocal provides AmountTextConfig.Default.copy(symbolRatio = 0.7),
) {
    AmountText(amount = 99.0)
}
```

### QuantityChanger

A minus / quantity / plus control with limits, steps and optional keyboard editing.

```kotlin
QuantityChanger(
    currentQuantity = quantity,
    quantityTransformer = { "$it pcs" },
    onQuantityChange = { quantity = it },
    quantityChangerConfig = QuantityChangerConfig.Default.copy(
        minimum = 0,
        maximum = 10,
        incrementer = 1,
        editable = true,
    ),
    onMinimumReached = { },
    onMaximumReached = { },
)
```

## Image

Load an image from a URL. It shows a progress indicator while loading.

```kotlin
val kImageState by rememberKImageState(KImageType.Url("https://picsum.photos/500"))

KImage(
    modifier = Modifier.size(200.dp),
    contentScale = ContentScale.Crop,
    kImageState = kImageState,
)
```

## PDF Viewer

Load a PDF from a URL and show it. It shows a progress indicator while loading.

```kotlin
val pdfViewerState by rememberPdfViewerState("https://example.com/file.pdf")

PdfViewer(
    modifier = Modifier.fillMaxSize(),
    pdfViewerState = pdfViewerState,
)
```

`PdfViewerState` is `Loading`, `Success(bytes)` or `Error(message)`.

## Geocoder

Turn coordinates into a place. Android and iOS only.

```kotlin
val geocoderHelper = getGeocoderHelper()

// Suspend function, returns null when no place is found
val geocoderData = geocoderHelper.fetchGeocoderData(latitude = 28.6139, longitude = 77.2090)
val city = geocoderData?.city
```

## About Developer

>  #### Reyaz Ahmad
> [![GitHub followers](https://img.shields.io/github/followers/reyazoct?style=for-the-badge&logo=github&label=Github)](https://github.com/reyazoct) [![Website](https://img.shields.io/website?url=https%3A%2F%2Freyaz.live&style=for-the-badge&label=reyaz.live)](https://reyaz.live) [![Website](https://img.shields.io/website?url=https%3A%2F%2Fwww.linkedin.com&style=for-the-badge&logo=linkedin&label=linkedin)](https://www.linkedin.com/in/ahmad-reyaz) [![Website](https://img.shields.io/website?url=https%3A%2F%2Fleetcode.com&style=for-the-badge&logo=leetcode&label=Leetcode)](https://leetcode.com/u/reyazoct)