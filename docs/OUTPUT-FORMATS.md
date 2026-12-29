# 輸出格式：SVG / VectorDrawable / ImageVector

三種格式都由核心的 segments **直接**產出，不經格式互轉
（不把 SVG 再解析成 VD/ImageVector）。

| 格式 | 用途 | 說明 |
| --- | --- | --- |
| SVG (`.svg`) | 中繼/參照 | 通用預覽與交換格式；JB Compose Desktop/iOS 支援，Android 不支援。選 VD/KT 時預設同時保留一份供參照（`--no-keep-svg` 可關）。 |
| VectorDrawable (`.xml`) | 傳統 Android | Android res/drawable 的 XML 向量圖，aapt2-safe 直接輸出，見 [VECTOR-DRAWABLE.md](VECTOR-DRAWABLE.md)。 |
| ImageVector (`.kt`) | Compose | Compose 的向量圖標準形態（`ImageVector.Builder`），Android/Desktop/iOS/Web Compose 共用。產出形態參考 [svg-to-compose](https://github.com/DevSrSouza/svg-to-compose) / [Valkyrie](https://github.com/ComposeGears/Valkyrie)，但由 segments 直接產、不引入其依賴。 |

## 命名規則

| 輸入 | Android res / CMP composeResources | ImageVector 屬性 |
| --- | --- | --- |
| `my-icon.png` | `my_icon` | `MyIcon` |
| `123 abc.jpg` | `ic_123_abc` | `Icon123Abc` |
| `already_snake.png` | `already_snake` | `AlreadySnake` |

- Android res/drawable 與 CMP `composeResources/drawable` 檔名
  都是 snake_case（小寫 a-z、0-9、底線）；`-` 只出現在
  qualifier 資料夾名（如 `drawable-night`），不可在資源檔名。
  `-` 與空白轉 `_`，數字開頭加 `ic_` 前綴。
- ImageVector 屬性名 PascalCase，數字開頭加 `Icon` 前綴；
  `.kt` 檔名與屬性名相同。

## CLI：多選來源、直接輸出路徑

```bash
# 多個輸入 + 三格式 + 輸出目錄（預設保留中繼 SVG）
java -jar ImageTracer.jar my-icon.png "123 abc.jpg" icons/ \
  --format=svg,vd,kt --out-dir=out --package=com.example.icons \
  --preset=small-icon
# out/my_icon.svg  out/my_icon.xml  out/MyIcon.kt
# out/ic_123_abc.svg  out/ic_123_abc.xml  out/Icon123Abc.kt

# 只產 VD 到 res/drawable（不保留 SVG）
java -jar ImageTracer.jar ic-logo.png --format=vd --no-keep-svg \
  --out-dir=app/src/main/res/drawable

# 舊式單檔用法仍支援
java -jar ImageTracer.jar icon.png icon.svg
```

- 輸入可多選：多個檔案、目錄（掃 png/jpg/jpeg/gif/bmp）。
- `--format` 逗號多選：`svg`、`vd`、`kt`。
- `--out-dir` 直接指定輸出目錄；未指定時寫到圖片同目錄。
- `--package` 指定 ImageVector 的 Kotlin package。
- `--keep-svg`（預設開）/`--no-keep-svg`：選 vd/kt 時是否
  同時輸出中繼 `.svg`。

## IDEA / Android Studio plugin

Project view 多選圖片右鍵 → Convert Image to SVG (ImageTracer)，
對話框可多選輸出格式（SVG / VectorDrawable / ImageVector，
預設 SVG）、勾選保留中繼 SVG、填輸出目錄（空 = 圖片同目錄）
與 Kotlin package；每檔依命名規則輸出，通知彙總結果。

## Kotlin API

```kotlin
val svg = ImageTracer.process(imageData, options)
val vd = ImageTracer.processVectorDrawable(imageData, options)
val kt = ImageTracer.processImageVector(
    imageData, options, name = "my-icon", packageName = "com.example.icons"
)
```

## ImageVector 產出形態與 64KB 上限

```kotlin
package com.example.icons

private var _myIcon: ImageVector? = null

public val MyIcon: ImageVector
    get() {
        if (_myIcon != null) return _myIcon!!
        _myIcon = ImageVector.Builder(
            name = "MyIcon",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fill = SolidColor(Color(0xFFFF0000)),
                pathFillType = PathFillType.EvenOdd
            ) {
                myIconPath0Chunk0()
            }
        }.build()
        return _myIcon!!
    }

private fun PathBuilder.myIconPath0Chunk0() {
    moveTo(1f, 2f)
    quadraticBezierTo(3f, 4f, 5f, 6f)
    close()
}
```

JVM 單一 method 有 64KB bytecode 上限，path 指令多時
（照片、複雜插畫）單一 Builder method 會編譯失敗。
產出器把每色 path 指令拆成每 chunk 至多 400 個指令的
`private fun PathBuilder.xxxChunkN()`，path block 依序呼叫。

## CI 實證

- core job：多檔 + `--format=svg,vd,kt --out-dir` 驗證三種
  產出與命名，含 keep-svg 開/關。
- android job：CLI 產 VD 進 `res/drawable`（aapt2 編譯）、
  產 ImageVector `.kt` 進 androidApp source，
  `assembleDebug` 真的編譯生成的 Kotlin。
