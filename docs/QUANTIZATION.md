# 色彩量化演算法

核心量化已拆分為策略介面（`shared/.../core/quantize/`），每個策略
獨立檔案、共用 palette 指派工具，由 `QuantizationEngine` 分派。
所有策略皆為自行實作（依公開論文／經典方法），未複製
murongg／marmooo 的 MIT 程式碼；借鏡的是「多策略拆分」的組織方式。

## 策略一覽

| 策略 | 來源 | 特性 | 適合 |
| --- | --- | --- | --- |
| `KMEANS` | imagetracerjava 原法 | RGB Manhattan 距離迭代平均；已改為種子隨機、決定性 | 與舊版輸出相容 |
| `KMEANS_LAB` | 本專案 | CIELAB 感知空間 K-Means，Median-Cut 種子 | 照片、品質優先 |
| `MEDIAN_CUT` | Heckbert 1982 | 加權中位數切 box，優先序 = 像素數 × 色域體積 | 一般用途預設推薦、Logo、插畫 |
| `OCTREE` | Gervautz & Purgathofer 1988；miguelemosreverte 版 Quantize.java 同系（ImageMagick 實作） | 八叉樹葉節點 + greedy farthest-point 選色，保留 accent 色 | 大圖、記憶體受限 |
| `WU` | Xiaolin Wu 1991 | 32³ histogram prefix-sum moments，貪婪最小化變異數切分 | 照片、少色數高品質 |
| `POPULARITY` | Boyle & Lippman | 5-bit histogram 熱門 bucket 平均 | 平坦色塊、保留原色 |
| `NEUQUANT` | Dekker 1994 方法的簡化自寫版 | Kohonen SOM + frequency/bias，Median-Cut 種子 | 照片漸層（較慢） |

## 共用選項

- `quantization`：策略（預設 `KMEANS` 相容舊版；新用途建議
  `MEDIAN_CUT` 或 `WU`）。
- `refineWithKMeans`：任一策略選完 palette 後，再跑 CIELAB
  K-Means 精修（hybrid，通常再降感知誤差）。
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
# --algorithm=kmeans|kmeans_lab|median_cut|octree|wu|popularity|neuquant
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
