# 專案關係與血緣（Provenance）

本文件記錄 `cybernhl/imagetracer` 與所有同名／相關專案的關係，避免把
「平行分支」誤認為「上游」，或把授權鏈搞錯。查證日期：2026-12-29。

## 結論

本專案是 **Java 那條線的後代**：核心演算法經
`imagetracerjs → imagetracerjava → Kotlin Multiplatform` 移植而來，
再加上本專案自己的增補。TypeScript 版（murongg）與 ESM/Deno 版
（marmooo）是從 JS 原版分出去的**平行分支（堂兄弟），不是本專案的上游**，
它們的 MIT 授權不管本專案；本專案的授權鏈是 **Unlicense**。

## 關係圖

```text
András Jankovics  imagetracerjs（JS 原版，Unlicense，現行 1.2.6）
├─ András Jankovics  imagetracerjava（Java desktop，1.1.2，Unlicense）
│    └─ miguelemosreverte/imagetracerjava（GitHub fork，1.1.4，Unlicense）
├─ András Jankovics  imagetracerandroid（Android 版，1.1.2，Unlicense）
├─ murongg/imagetracer（TypeScript，2022，MIT）          ← 平行分支
└─ marmooo/imagetracer（JS，ESM/Deno，2024，MIT）        ← 平行分支

cybernhl/imagetracer（本專案，CMP+KMP）
  主要血緣：imagetracerjava 那條線
  本專案增補：多種量化演算法策略、CIELAB、Cubic Bezier、銳角偵測、
              縫隙消除、Compose UI、IDEA/Android Studio plugin、CI
```

## 逐一說明

| 專案 | 作者／年份 | 授權 | 與本專案的關係 |
| --- | --- | --- | --- |
| [jankovicsandras/imagetracerjs](https://github.com/jankovicsandras/imagetracerjs) | András Jankovics | Unlicense | **祖先**。JS 原版，點陣圖轉 SVG，現行 1.2.6。本專案不是直接從 1.2.6 移植（新版選項本專案沒有），而是經 Java 版。 |
| [jankovicsandras/imagetracerjava](https://github.com/jankovicsandras/imagetracerjava) | András Jankovics，2015 | Unlicense | **直接上游**。原作者自述為 imagetracer.js 的 Java port，1.1.2。本專案核心保留其 package 名 `jankovicsandras.imagetracer`，`TracingOptions` 預設值與其 CLI 預設逐項相同。 |
| [jankovicsandras/imagetracerandroid](https://github.com/jankovicsandras/imagetracerandroid) | András Jankovics | Unlicense | **同源參考**。原作者的 Android 版（1.1.2），`BufferedImage → Bitmap` 的適配思路來源；本專案 Android 入口已改用 Compose，不直接依賴它。 |
| [miguelemosreverte/imagetracerjava](https://github.com/miguelemosreverte/imagetracerjava) | Miguel E.，2017 fork | Unlicense | **上游的改良 fork**。原作者在 README 推薦的重構版，1.1.4；1.1.3 匯入 Adam Doppelt 的 `Quantize.java`（ImageMagick quantize.c 的 **Octree** 實作）取代 K-means 量化並拆小檔案；1.1.4 只是 Maven 化。另有 `PDFUtils.java`（endanke 的 PR，2020 年合入上游）提供 PDF 輸出，README 未提及。 |
| [murongg/imagetracer](https://github.com/murongg/imagetracer) | murongg，2022 | MIT | **平行分支，非上游**。TypeScript 重寫版，npm 套件 `imagetracer`。其 API（`imageTracer.imageToSVG` 等）在本專案沒有痕跡。 |
| [marmooo/imagetracer](https://github.com/marmooo/imagetracer) | marmooo，2024 | MIT | **平行分支，非上游**。JS 版，支援 ESM/Deno，量化拆到 `@marmooo/color-reducer` 提供多種演算法，API 為 `toSVG`／`toTraceData`。本專案借鏡的是「量化演算法拆分、多策略」這個**想法**，演算法為自行實作，未複製其程式碼。 |
| [cybernhl/imagetracerjava](https://github.com/cybernhl/imagetracerjava/tree/dfefa480dc8099c99e827085d8f857b73ab21a2e)（submodule） | forked from jankovicsandras/imagetracerjava | Unlicense | 本專案的 fork，submodule 釘在 `dfefa48`。參考／舊模組，app 不依賴它。 |
| [cybernhl/imagetracerjava_miguelemosreverte](https://github.com/cybernhl/imagetracerjava_miguelemosreverte/tree/3b5b5f0bc414c2fd3b0ea16c28573720a2cd38ef)（submodule） | forked from miguelemosreverte/imagetracerjava | Unlicense | 本專案的 fork，submodule 釘在 `3b5b5f0`。名稱加後綴是為了與原版 imagetracerjava 區分。 |
| [cybernhl/imagetracerandroid](https://github.com/cybernhl/imagetracerandroid/tree/a4d696f02c3277050afa03a12c92e1f134567ef2)（submodule） | forked from jankovicsandras/imagetracerandroid | Unlicense | 本專案的 fork，submodule 釘在 `a4d696f`。參考／舊模組，app 不依賴它。 |

## 本專案自己的增補（上游沒有）

- Kotlin Multiplatform 核心（`shared`）：Android、JVM、iOS、JS、WasmJs 共用。
- 量化演算法策略拆分（`core/quantize/`）：K-Means、K-Means in CIELAB、
  Median-Cut、Modified Median-Cut 式優先序、Octree、Wu variance、
  Popularity、NeuQuant，及 Floyd–Steinberg dithering 選項與
  「先量化、再以 CIELAB K-Means 精修」的 hybrid 選項。
  詳見 [QUANTIZATION.md](QUANTIZATION.md)。
- `useCIELAB`、`useCubic`（三次貝塞爾）、`cornerDetection`（銳角偵測）、
  `gapFilling`（縫隙消除）等優化開關。
- Compose Multiplatform UI（`common`）與 Android/Desktop/iOS/Web/CLI 入口。
- IntelliJ IDEA／Android Studio plugin（`plugin/idea`）。
- GitHub Actions CI 自動產出各平台 artifact。

## 授權鏈

```text
imagetracerjs (Unlicense)
  → imagetracerjava / imagetracerandroid (Unlicense)
    → miguelemosreverte fork (Unlicense)
      → cybernhl/imagetracer (Unlicense，見根目錄 LICENSE)
```

murongg 與 marmooo 的 MIT 只涵蓋他們自己的重寫版，與本專案無關。
本專案新增程式碼同樣以 Unlicense 釋出。

## 更正紀錄

- miguelemosreverte 版的 Octree 與 PDF 曾被誤判為文件誤寫
  （2026-12-29 查證更正）：`Quantize.java` 檔頭明寫是 ImageMagick
  quantize.c 的 oct-tree 實作（Adam Doppelt），`PDFUtils.java`
  是 2020 年合入上游的 PR；兩者都存在，只是 README 沒寫。
  本專案 `core/quantize/OctreeQuantizer.kt` 是自行實作，未複製該檔。
- 三個 `cybernhl/*` submodule 經維護者確認皆為 fork（見上表連結與
  釘住的 commit，2026-12-29 核對公開頁面，README 與上游一致：
  imagetracerjava/imagetracerandroid 為 1.1.2、miguelemosreverte 版
  為 1.1.4，含 Octree 版 Quantize.java 與 PDFUtils）。fork 內是否有
  本地修改未逐檔核對，不宣稱與上游逐字相同。
