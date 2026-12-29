# 色彩量化演算法

核心量化已拆分為策略介面（`shared/.../core/quantize/`），每個策略
獨立檔案、共用 palette 指派工具，由 `QuantizationEngine` 分派。
所有策略皆為自行實作（依公開論文／經典方法），未複製
murongg／marmooo 的 MIT 程式碼；借鏡的是「多策略拆分」的組織方式。

## 策略一覽

| 策略 | 來源 | 特性 | 適合 |
| --- | --- | --- | --- |
| `KMEANS` | imagetracerjava 原法 | RGB Manhattan 距離迭代平均；已改為種子隨機、決定性 | 與舊版輸出相容 |
| `KMEANS_LAB` | 本專案 | CIELAB 感知空間 K-Means，Median-Cut 種子 | 相容舊輸出 |
| `KMEANS_OKLAB` | Ottosson 2020 OKLab | OKLab 空間 K-Means，藍/紫色相不漂移 | 照片、品質優先（2026 預設感知空間） |
| `MEDIAN_CUT` | Heckbert 1982 | 加權中位數切 box，優先序 = 像素數 × 色域體積 | 一般用途預設推薦、Logo、插畫 |
| `OCTREE` | Gervautz & Purgathofer 1988；miguelemosreverte 版 Quantize.java 同系（ImageMagick 實作） | 八叉樹葉節點 + greedy farthest-point 選色，保留 accent 色 | 大圖、記憶體受限 |
| `WU` | Xiaolin Wu 1991 | 32³ histogram prefix-sum moments，貪婪最小化變異數切分 | 照片、少色數高品質 |
| `POPULARITY` | Boyle & Lippman | 5-bit histogram 熱門 bucket 平均 | 平坦色塊、保留原色 |
| `NEUQUANT` | Dekker 1994 方法的簡化自寫版 | Kohonen SOM + frequency/bias，Median-Cut 種子 | 照片漸層（較慢） |

## 共用選項

- `quantization`：策略（預設 `KMEANS` 相容舊版；新用途建議
  `MEDIAN_CUT` 或 `WU`）。
- `refineWithKMeans`：任一策略選完 palette 後，再跑 OKLab
  Lloyd relaxation 精修（hybrid，降低平均 OKLab ΔE）。
- `despeckle`：區域清理，小於門檻像素的孤立同色區域改派周圍
  多數色（VTracer/Potrace 的 speckle removal），減少碎路徑。
- `optimizeCurves`（預設開）：opticurve 合併相鄰 quadratic
  segment（誤差仍在 qtres 內），減少節點數。
- `cornerDetection`：方向變化大的 internode 強制分段，
  銳角不被曲線平滑掉（sharp/small-icon preset 預設開）。
- 保真度：`ImageTracer.fidelity(imgd, indexed)` 回傳平均
  OKLab ΔE，CLI 會印出，可客觀比較策略與參數。
- `dithering`：Floyd–Steinberg 誤差擴散指派。漸層平滑，但製造
  孤立像素、路徑變碎；照片預覽可用，Logo 向量化不要開。
- `randomSeed`：K-Means／NeuQuant 的隨機種子，預設 42，
  同輸入同參數輸出一致。
- 舊開關 `useOctree`／`useCIELAB` 保留相容：`quantization` 未明確
  指定非 KMEANS 時，`useOctree=true` 等同 `OCTREE`。

## 使用方式

Kotlin：

```kotlin
val options = TracingOptions(
    quantization = QuantizationAlgorithm.WU,
    numberofcolors = 16,
    refineWithKMeans = true
)
val svg = ImageTracer.process(imageData, options)
```

CLI：

```bash
java -jar ImageTracer.jar input.png output.svg --algorithm=wu --colors=16 --refine
# --algorithm=kmeans|kmeans_lab|kmeans_oklab|median_cut|octree|wu|popularity|neuquant
# 其他旗標：--dither --seed=N --cubic --gap-filling
```

JavaScript／TypeScript／Deno（ESM，JS target 的 `@JsExport` facade）：

```js
import { traceRgbaToSvg, quantizationAlgorithms } from "./imagetracer.mjs";
const svg = traceRgbaToSvg(width, height, rgbaInt32Array, 16, "median_cut", false);
```

CI 的 web job 會產出 JS distribution（含 `.d.ts`）；Deno 可直接
import 該 ESM 模組（本專案未在 CI 內跑 Deno 驗證，屬未驗證路徑）。

IDEA／Android Studio plugin 的對話框可直接選策略，見
[plugin/idea/README.md](../plugin/idea/README.md)。

## 未加入的演算法（與理由）

- **SColorQ（spatial quantization）**：同時最佳化 palette 與 dither，
  少色數效果好，但輸出像素分布碎、與路徑掃描目標衝突。
- **Binary Split（Orchard & Bouman）**：與 Wu 同屬變異數切分，
  Wu 已覆蓋且實作較單純。
- **Fuzzy C-Means**：文獻顯示相對 hard K-Means 無明顯優勢、較慢。


## 2026 技術取捨：為什麼不接 AI 模型

2026 的共識是古典 tracer 仍勝過 AI 向量化模型：StarVector、
OmniSVG 等需要 16GB+ GPU、單張 10-80 秒，且在公開 benchmark
上輸給 VTracer 這類古典管線。因此本專案不接 AI 模型，而是把
VTracer/Potrace 的現代技法搬進純 Kotlin 核心：OKLab 感知量化、
despeckle 區域清理、opticurve 節點削減、corner 保留、
ΔE 保真度量測與 SVG 輸出瘦身。全部平台（Android/JVM/iOS/Web/
IDE plugin）共用同一份實作、決定性輸出、無 GPU 依賴。
