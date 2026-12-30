# ImageTracer — IntelliJ IDEA / Android Studio Plugin

在 IDE 內把點陣圖轉成 SVG：Project view 右鍵圖片（PNG/JPG/GIF/BMP）
→ **Convert Image to SVG (ImageTracer)**，或 Tools 選單。輸出 `.svg`
寫在圖片同目錄。對話框可選量化演算法、色數、精修、dithering、Cubic Bezier、
gap filling，並多選輸出格式（SVG / VectorDrawable XML /
ImageVector Kotlin）、保留中繼 SVG、輸出目錄與 Kotlin package。
多選圖片時每檔依命名規則輸出，見 [docs/OUTPUT-FORMATS.md](../../docs/OUTPUT-FORMATS.md)。

## 相容性

- 只依賴 `com.intellij.modules.platform`，IntelliJ IDEA 與
  Android Studio 皆可安裝。
- 以 IntelliJ Platform 2024.3（build 243）編譯，`sinceBuild=243`、
  無 `untilBuild` 上限，向前相容新版（含 2025.3 統一版 IDEA）。
- 演算法本體是 repo 的 `:shared` KMP 核心，與 Android/Desktop/
  Web/CLI 共用同一份實作（見 [docs/QUANTIZATION.md](../../docs/QUANTIZATION.md)）。

## 建置與安裝

```bash
./gradlew :ideaPlugin:buildPlugin
# 產出 plugin/idea/build/distributions/ideaPlugin-1.0.0.zip
```

IDE 內 Settings → Plugins → ⚙ → Install Plugin from Disk，
選 plugin zip 後重啟。從 CI 下載的
**`imagetracer-idea-plugin.zip` 本身就是 plugin zip，不要解壓**，
直接選它安裝（artifact zip 內部直接是 `ideaPlugin/lib/*.jar`）。

> ⚠️ 安裝地雷（2026-12-30 實機回報，兩次截圖）：
> - 舊版 CI 上傳單一 `ideaPlugin-1.0.0.zip` 檔，GitHub artifact
>   再包一層變雙層 zip，直接裝下載的 artifact 會報
>   "Fail to load plugin descriptor"。已修：CI 改上傳 staging
>   目錄內容，artifact zip = plugin zip。
> - 也**不要只裝解開的 `ideaPlugin-1.0.0.jar`**：核心 `:shared`
>   在 plugin zip 的 `lib/` 裡，單裝 jar 執行會
>   `NoClassDefFoundError: QuantizationAlgorithm`。
> - 正確結構必須是
>   `ideaPlugin/lib/ideaPlugin-1.0.0.jar`（含
>   `META-INF/plugin.xml`）+ `ideaPlugin/lib/shared*.jar` 等相依，
>   zip 內所有 entry 都在 `ideaPlugin/lib/` 下，結構不對 CI 直接 fail；
>   另已停用無用的 buildSearchableOptions、CI 加 verifyPlugin
>   對新版 IDE 驗證。

打 `v*` tag 時 plugin zip 附在 GitHub Release（同樣直接安裝、
不要解壓）。

本機除錯：`./gradlew :ideaPlugin:runIde` 會開一個沙箱 IDE。

## 結構

| 檔案 | 職責 |
| --- | --- |
| `ConvertToSvgAction.kt` | 右鍵/Tools 動作、背景任務、通知 |
| `ConvertOptionsDialog.kt` | 演算法與選項對話框 |
| `ImageFileConverter.kt` | 純轉換邏輯（不依賴 IDE API，可單元測試） |
| `META-INF/plugin.xml` | plugin 描述、動作註冊 |
