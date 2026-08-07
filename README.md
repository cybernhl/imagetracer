# Imagetracer 多平台影像向量化專案

本專案是一個功能強大的點陣圖 (Raster) 轉向量圖 (Vector/SVG) 工具，支援 Android、JVM (Desktop/CLI) 以及 Web (JS/WasmJs) 多種平台。核心演算法基於 [imagetracer.js](https://github.com/jankovicsandras/imagetracerjs) 的 Java/Kotlin 移植與優化版本。

## 專案結構與模組說明

本專案採用 Kotlin Multiplatform (KMP) 架構，將核心邏輯與平台呈現分離：

*   **`:shared` (Kotlin Multiplatform)**: 跨平台核心數據模型與基礎工具類。
*   **`:common` (Compose Multiplatform)**: 跨平台 UI 元件，包含主介面、影像顯示與 SVG 渲染邏輯，支援 Android、Desktop 與 Web。
*   **`:app/webApp`**: Web 平台實現，同時支援 **Kotlin/JS** 與 **Kotlin/WasmJs**。
*   **`:app/androidApp`**: 現代化 Android 應用（基於 Compose）。
*   **`:app/desktopApp`**: 桌面版應用（基於 Compose for Desktop）。
*   **`:imagetracerjava`**: 原始 Java 核心庫移植。
*   **`:imagetracerjava_miguelemosreverte`**: 優化版 Java 核心，採用 **Octree (八分樹)** 色彩量化演算法並支援 PDF 導出。
*   **`:imagetracerandroid`**: 傳統 Android 版本實現。
*   **`:jvmcli`**: JVM 命令行工具。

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

## 授權資訊

本專案繼承原始作者的作品，採用 **The Unlicense / PUBLIC DOMAIN** 授權，您可以自由地複製、修改、發布或銷售此軟體。

---

**相關文件與深入分析**:
*   [核心演算法詳解 (Process Overview)](imagetracerjava/process_overview.md)
*   [決定性追蹤設定 (Deterministic Tracing)](imagetracerjava/deterministic.md)
*   [專案架構優化與未來提案 (Advanced Analysis)](docs/Imagetracer_Analysis_Report.md)
