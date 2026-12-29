# Android VectorDrawable 輸出

## 評估：為什麼 svg2vector 產出預覽可過、aapt2 失敗

Android Studio 的預覽渲染器寬容，aapt2（資源編譯器）嚴格。
第三方 SVG→VectorDrawable 工具（如 svg2vector.com）的產出常見：

- 重複屬性或 VectorDrawable 不合法的屬性 → aapt2 直接拒絕
- `rgb()` / `rgba()` 顏色 → VD 只接受 `#RGB`/`#ARGB`/`#RRGGBB`/`#AARRGGBB`
- `style`、`filter`、`text`、`mask`、`use`、`defs`、漸層等
  SVG 功能 → VectorDrawable 不支援
- SVG 的 `fill-rule="evenodd"` → VD 要寫 `android:fillType="evenOdd"`

結論：解法不是修 SVG 轉換，而是**核心直接輸出 VD**。
本專案手上有 segments（路徑段），不經 SVG 中間格式，
由 `VectorDrawableGenerator` 直接產 aapt2-safe 的 XML。

## 使用方式

Kotlin：

```kotlin
val xml = ImageTracer.processVectorDrawable(imageData, TracingPresets.smallIcon())
```

CLI：

```bash
java -jar ImageTracer.jar icon.png icon.xml --format=vd --preset=small-icon
```

IDEA / Android Studio plugin：對話框勾
「Android VectorDrawable (.xml, aapt2-safe) instead of SVG」。

產出放進 `res/drawable/` 即可當 drawable 使用。
CI 的 Android job 每次都會用 CLI 產生一份 VD 放進
`res/drawable/ic_imagetracer_smoke.xml` 再 `assembleDebug`，
aapt2 編譯通過才算綠（實證，非宣稱）。

## 輸出規則

- `<vector>`：`android:width/height`（dp）與
  `viewportWidth/Height` = 圖片尺寸 × `scale`
- 每種顏色一個 `<path>`，`android:fillColor="#AARRGGBB"`、
  `android:fillType="evenOdd"`（洞/複合路徑正確）
- `strokewidth > 0` 或 `gapFilling` 時加 `strokeColor`/
  `strokeWidth`；gapFilling 另加 round line join/cap
- `pathData` 只用 M/L/Q/C/Z，數字 plain（去尾零）
- 無 desc、無重複屬性、無 rgb()

## 注意事項

- **API 24+**：`fillType="evenOdd"` 需要 API 24。
  本專案 androidApp minSdk 24，可直接用；若你的 app minSdk
  更低，需把 VD 放 `drawable-v24/` 並另備 PNG fallback，
  或改用 nonzero 並接受洞可能填滿。
- **path 數量與檔案大小**：顏色數與路徑複雜度決定大小。
  照片類圖片 VD 會很大且渲染慢；VD 適合圖示/Logo/插畫。
  建議 `--colors` 控制在 16 以下、開 `despeckle` 清碎區域。
- **tint**：產出是多色 VD，`android:tint` 會把所有 path
  染成同一色（alpha 保留）。要做可 tint 的單色圖示，
  請用 `--colors=2` 或後製把 fillColor 改成 `?attr/colorControlNormal`
  等主題色。
- **不支援**：漸層、陰影、文字、mask——這些在量化描邊
  管線裡本來就不存在，需要的話請用 SVG 輸出。
