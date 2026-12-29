# Imagetracer 專案架構分析與優化報告

本文件旨在分析 `Imagetracer` 專案中三個主要模組的技術原理、演算法演進以及平台移植的差異，並探討業界先進的優化方向。

## 1. 核心邏輯與基礎原理 (ImageTracer Baseline)

`imagetracerjava` (由 András Jankovics 開發) 是此專案的基石，其核心是將點陣圖 (Raster) 轉換為向量圖 (Vector/SVG) 的六大步驟：

1.  **色彩量化 (Color Quantization)**：使用 K-means 分群減少色彩。
2.  **圖層分離與邊緣檢測**：為每個顏色建立二值圖層。
3.  **路徑掃描 (Pathscan)**：沿著像素邊緣節點追蹤路徑。
4.  **座標插值 (Interpolation)**：平滑離散節點。
5.  **路徑追蹤與擬合**：使用直線與二次貝塞爾曲線 (Quadratic) 擬合。
6.  **SVG 渲染**：輸出 SVG Path 指令。

---

## 2. 進階優化版：miguelemosreverte 版本
*   **演算法升級**：匯入 Adam Doppelt 的 `Quantize.java`（ImageMagick 的 Octree 實作）取代 K-means 量化，改善 palette 飽和度（1.1.3）；1.1.4 只是 Maven 化；另有 PDF 輸出（PDFUtils，2020 年 PR 合入）。
*   **架構重整**：將邏輯拆解為多個較小的檔案。
*   查證（2026-12-29）：Octree 與 PDF 都存在於上游 miguelemosreverte 版（README 未提）；本專案的 Octree 為自行實作，見 [PROVENANCE.md](PROVENANCE.md)。

---

## 3. Android 平台移植分析 (ImagetracerAndroid)
*   **庫替換**：`BufferedImage` -> `Bitmap`。
*   **環境適配**：處理 Android 10+ 的 Scoped Storage 限制，使用 `getExternalFilesDir` 進行本地存取。

---

## 4. 進階架構提案：基於物體導向的流水線 (Proposed by User & AI)

針對現有 `Pathscan` 邏輯的不足，建議引入現代電腦視覺流程：

### A. 全域坐標系建立 (Spatial Coordinate System)
*   **概念**：不再僅將像素視為陣列索引，而是將每個像素映射到一個帶有幾何屬性的點物件。
*   **效益**：便於進行亞像素 (Sub-pixel) 對齊，確保在不同解析度下的向量化精度一致。

### B. 連通分量標記 (Connected Component Labeling, CCL)
*   **取代 Pathscan**：使用 CCL 演算法（如二元影像標記）來識別獨立的「物體區域 (Blobs)」。
*   **效益**：能精確識別島嶼與孔洞的層級關係（Hierarchy），有效解決複雜圖形中的父子路徑包含問題。

### C. 特徵與形狀分析 (Shape Analysis)
*   **技術**：計算連通區域的幾何矩 (Geometric Moments)。
*   **幾何原形識別**：若偵測到圓度 (Circularity) 接近 1，直接輸出 `<circle>` 或 `<ellipse>`。
*   **噪點移除**：基於物理面積而非路徑長度進行過濾，能更準確地清除噪點而不誤傷細長線條。

### D. 全域優化擬合 (Global Spline Optimization)
*   **三次貝塞爾曲線 (Cubic Bezier)**：引入控制點更靈活的三次曲線擬合。
*   **演算法**：使用最小平方法 (Least Squares) 進行全域擬合，而非目前的局部遞迴切割，能產出點數更少、線條更優美的向量結果。

---

## 5. 業界進階優化技術 (Advanced Tech Stack)

1.  **感知色彩空間 (CIELAB)**：使用感知均勻的色彩空間進行量化，確保視覺一致性。
2.  **銳角偵測 (Corner Detection)**：識別幾何圖形中的尖點，避免 Logo 向量化後出現圓角問題。
3.  **縫隙消除 (Gap Filling)**：透過路徑微量重疊 (Overlapping) 消除 SVG 邊緣白線現象。

---

**撰寫者**: Neo (AI Assistant)
**日期**: 2026-08-02
