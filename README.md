# Imagetracer 多平台影像向量化專案

本專案是一個功能強大的點陣圖 (Raster) 轉向量圖 (Vector/SVG) 工具，支援 Android、JVM (Desktop/CLI)、Web (JS/WasmJs) 以及 IntelliJ IDEA / Android Studio plugin。核心演算法經 Java 版移植到 Kotlin Multiplatform，並加入多種色彩量化策略。

## 專案關係（血緣）

本專案是 **Java 那條線的後代**；TypeScript 版與 ESM/Deno 版是平行分支，不是上游。完整查證見 [docs/PROVENANCE.md](docs/PROVENANCE.md)。

```text
András Jankovics  imagetracerjs（JS 原版，Unlicense，1.2.6）
├─ imagetracerjava（Java desktop，1.1.2，Unlicense）── 直接上游
│    └─ miguelemosreverte/imagetracerjava（fork，1.1.4，Unlicense）
├─ imagetracerandroid（Android 版，1.1.2，Unlicense）
├─ murongg/imagetracer（TypeScript，2022，MIT）     ← 平行分支，非上游
└─ marmooo/imagetracer（JS ESM/Deno，2024，MIT）    ← 平行分支，非上游

cybernhl/imagetracer（本專案，CMP+KMP，Unlicense）
  submodule 皆為本專案的 fork：
  - cybernhl/imagetracerjava                forked from jankovicsandras/imagetracerjava
  - cybernhl/imagetracerjava_miguelemosreverte  forked from miguelemosreverte/imagetracerjava
  - cybernhl/imagetracerandroid             forked from jankovicsandras/imagetracerandroid
```

## 專案結構與模組說明

本專案採用 Kotlin Multiplatform (KMP) 架構，將核心邏輯與平台呈現分離：

*   **`:shared` (Kotlin Multiplatform)**: 跨平台核心數據模型與基礎工具類。
*   **`:common` (Compose Multiplatform)**: 跨平台 UI 元件，包含主介面、影像顯示與 SVG 渲染邏輯，支援 Android、Desktop 與 Web。
*   **`:app/webApp`**: Web 平台實現，同時支援 **Kotlin/JS** 與 **Kotlin/WasmJs**。
*   **`:app/androidApp`**: 現代化 Android 應用（基於 Compose）。
*   **`:app/desktopApp`**: 桌面版應用（基於 Compose for Desktop）。
*   **`:imagetracerjava`**: 原始 Java 核心庫移植。
*   **`:imagetracerjava_miguelemosreverte`**: miguelemosreverte 的 fork（submodule），匯入 Adam Doppelt 的 `Quantize.java`（Octree）取代 K-means 並重構，另有 PDF 輸出（PDFUtils）。
*   **`:imagetracerandroid`**: 傳統 Android 版本實現。
*   **`:jvmcli`**: JVM 命令行工具（`--algorithm=` 選量化策略）。
*   **`:ideaPlugin`** (`plugin/idea`): IntelliJ IDEA / Android Studio plugin，右鍵圖片轉 SVG。
*   **量化策略** (`shared/.../core/quantize/`): K-Means、K-Means in CIELAB、K-Means in OKLab、Median-Cut、Octree、Wu、Popularity、NeuQuant，見 [docs/QUANTIZATION.md](docs/QUANTIZATION.md)。
*   **2026 品質升級**: OKLab 感知量化與精修、despeckle 區域清理、opticurve 節點削減、corner 銳角保留、OKLab ΔE 保真度量測、SVG 輸出瘦身。不接 AI 模型（StarVector/OmniSVG 需大 GPU 且 benchmark 輸 VTracer），採 VTracer/Potrace 古典技法純 Kotlin 實作，理由見 [docs/QUANTIZATION.md](docs/QUANTIZATION.md)。

## 核心演算法流程 (Process Overview)

影像向量化遵循以下六大步驟：

1.  **色彩量化 (Color Quantization)**: 透過 K-means 或 Octree 演算法減少影像色彩數量，建立索引影像。
2.  **圖層分離 (Layering)**: 為每個顏色建立獨立的二值化圖層，偵測邊緣節點。
3.  **路徑掃描 (Pathscan)**: 追蹤邊緣節點形成路徑鏈。
4.  **座標插值 (Interpolation)**: 平滑路徑節點。
5.  **路徑追蹤與擬合 (Tracing & Fitting)**: 使用直線與 **二次貝塞爾曲線 (Quadratic Bezier)** 擬合插值後的路徑。
6.  **SVG 渲染**: 將幾何數據轉換為標準 SVG Path 標籤。

## 技術與編譯說明 (Build & ABI Fixes)

為了維持多平台（尤其是 WasmJs）的穩定性與效能，本專案在環境設定上進行了以下關鍵調整：

### 1. Kotlin 版本與 ABI 兼容性
專案目前鎖定 **Kotlin 2.4.10**。
*   **原因**: Web 平台（WasmJs）與最新的 Compose Multiplatform 需要 ABI 2.4.0 才能確保編譯穩定性。
*   **KSP 兼容**: 配合 Kotlin 2.4.10，KSP 工具版本設定為 **2.3.11**。

### 2. Kotlin Daemon 啟動問題修復
修復了 `The daemon has terminated unexpectedly` 與 `Unknown arguments: --daemon-logsPath` 的錯誤。
*   **解決方案**: 在 `gradle.properties` 中強制啟用 `kotlin.compiler.execution.strategy=in-process`。

### 3. Web 平台支援 (WasmJs)
*   支援實驗性的 **Kotlin/WasmJs** 渲染，提供比 JS 版本更快的計算效能。
*   解決了 Wasm 環境下 `org.khronos.webgl.Uint8ClampedArray` 與 Kotlin `ByteArray` 相互操作的記憶體邊界問題。

## 運行環境要求

*   **JDK**: 21 (由 Foojay Toolchain 自動管理)
*   **Gradle**: 9.4.1
*   **Android SDK**: compileSdk 37, minSdk 24

## 小圖輸出很差？（smiley 12x12 的教訓）

預設參數（`ltres/qtres=1`、`pathomit=8`、`stroke-width=1`）是為一般尺寸圖片設計的。
用在 12x12 的 smiley 上：誤差門檻 1px 相對半徑 5px 的臉太大（曲線被壓成折線）、
描邊 1 單位佔圖寬 1/12（眼睛嘴巴被描邊吃掉），怎麼調色數都沒用，因為圖只有兩色、
問題不在量化。原 JS 範例用的是 `ltres 0.1, scale 10`。

解法：用 preset（CLI `--preset=small-icon`，或 `TracingPresets.smallIcon()`）：
`ltres/qtres=0.1, pathomit=0, scale=10, strokewidth=0`。
其他 preset：`curvy`、`detailed`、`sharp`、`smoothed`、`posterized`。

## CI 自動產出

GitHub Actions（`.github/workflows/build.yml`）在 push / PR / 手動觸發時自動產出：

- 核心測試（JVM + JS Node）與 CLI fat jar（含 smoke test）
- Android debug APK
- Desktop distributable（Linux / Windows / macOS；macOS .app 已 ad-hoc 簽名並驗證）
- Web distribution（JS + WasmJs，含 TypeScript 定義）
- iOS framework（simulator arm64）
- IDEA / Android Studio plugin zip（下載的
  `imagetracer-idea-plugin.zip` 本身就是 plugin zip，**不要解壓**，
  直接 Install Plugin from Disk 選它；也不要只裝裡面的 jar，
  見 [plugin/idea/README.md](plugin/idea/README.md)）

Desktop / Android / Web app 的輸出設置：主畫面可勾選輸出格式
（SVG / VectorDrawable XML / ImageVector Kotlin，預設 SVG）、
保留中繼 SVG、輸出資料夾與檔名基底；一次描邊多格式輸出，
檔名依命名規則（snake_case / PascalCase）。Desktop 寫入指定
資料夾（預設 `~/Documents/ImageTracer`），Web 走瀏覽器下載，
Android/iOS 寫入 app 文件目錄。

打 `v*` tag 時另自動建立 GitHub Release 並附上上述產出。

## 授權資訊

本專案繼承原始作者的作品，採用 **The Unlicense / PUBLIC DOMAIN** 授權（見 [LICENSE](LICENSE)），您可以自由地複製、修改、發布或銷售此軟體。murongg / marmooo 的 MIT 只涵蓋他們自己的重寫版，與本專案無關。

---

**相關文件與深入分析**:
*   [核心演算法詳解 (Process Overview)](imagetracerjava/process_overview.md)
*   [決定性追蹤設定 (Deterministic Tracing)](imagetracerjava/deterministic.md)
*   [專案架構優化與未來提案 (Advanced Analysis)](docs/Imagetracer_Analysis_Report.md)
*   [專案關係與血緣 (Provenance)](docs/PROVENANCE.md)
*   [色彩量化演算法](docs/QUANTIZATION.md)
*   [Android VectorDrawable 輸出](docs/VECTOR-DRAWABLE.md)：核心直接產 aapt2-safe VD（`--format=vd`），不經 SVG 轉換
*   [輸出格式](docs/OUTPUT-FORMATS.md)：SVG（中繼）/ VectorDrawable（傳統 Android XML）/ ImageVector（Compose .kt）、命名規則、多選與輸出路徑
