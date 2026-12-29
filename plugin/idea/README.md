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
# 產出 plugin/idea/build/distributions/ImageTracer-1.0.0.zip
```

IDE 內 Settings → Plugins → ⚙ → Install Plugin from Disk，
選該 zip 後重啟。CI 也會自動產出 plugin zip artifact，
打 `v*` tag 時附在 GitHub Release。

本機除錯：`./gradlew :ideaPlugin:runIde` 會開一個沙箱 IDE。

## 結構

| 檔案 | 職責 |
| --- | --- |
| `ConvertToSvgAction.kt` | 右鍵/Tools 動作、背景任務、通知 |
| `ConvertOptionsDialog.kt` | 演算法與選項對話框 |
| `ImageFileConverter.kt` | 純轉換邏輯（不依賴 IDE API，可單元測試） |
| `META-INF/plugin.xml` | plugin 描述、動作註冊 |
