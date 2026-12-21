# Golux 插画与图标（自制素材）

`make_art.py` 用代码手绘全部图形（SVG），`render.mjs` 用无头 Chromium 渲染成两端需要的图片。
**没有使用任何第三方图片、字体或素材**，版权归本项目所有，可商用。

| 文件 | 用途 |
|---|---|
| `svg/att_*.svg` | 7 个景点插画（双子塔、黑风洞、云顶、乔治市、天空之桥、马六甲红屋、金马伦） |
| `svg/brand_icon.svg` | App 图标：黑底 + 品牌金 `#B8935A` 几何「G」 |
| `svg/brand_mark.svg` | 欢迎页 / 关于页品牌标识（同一个「G」，圆形） |
| `preview/` | 预览图（PR 与文档用） |

重新生成：

```bash
python3 design/art/make_art.py
NODE_PATH=$(npm root -g) node design/art/render.mjs   # 需要 Node + Playwright（Chromium）
```

输出位置：
- Android：`android/app/src/main/res/drawable-nodpi/att_*.jpg`；启动图标是矢量 `drawable/ic_launcher_foreground.xml`（与 `G_PATH` 同一几何）+ 背景色 `#111111`，欢迎页标识 `drawable/brand_mark.xml`。
- iOS：`ios/Golux/Resources/Assets.xcassets/` 下的 `att_*.imageset`、`BrandMark.imageset`、`AppIcon.appiconset/AppIcon-1024.png`（不透明 1024×1024）。
