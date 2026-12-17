# Golux 设计规范

| 规则 | iOS（SwiftUI） | Android（Jetpack Compose） |
|---|---|---|
| 原生优先 | NavigationStack、TabView、原生分段控件、`.searchable`、`.sheet`、Menu、MapKit | Compose + Material3 基础组件、ModalBottomSheet、Google Maps Compose、AppCompat 应用内语言 |
| 浅色 = 白色 | `preferredColorScheme(.light)`，`UIUserInterfaceStyle = Light`，背景 `#FFFFFF` | `Theme.AppCompat.Light`，背景 `#FFFFFF` |
| 标题在最顶部居中 | `.navigationBarTitleDisplayMode(.inline)`（`goluxPage()`） | `TopBar()` 居中标题 |
| 按钮 | 胶囊 `CapsuleButtonStyle`，图标按钮 `CircleIconButton` | `CapsuleButton`、`CircleIconButton` |
| 语言 | 中文 / English / Bahasa Melayu（`L("key")`） | 同（`stringResource`） |

## 颜色
`label #111111` · `secondary #8E8E93` · `fill #F5F5F7` · `separator #E5E5EA` · 品牌金 `#B8935A`（少量点缀）
状态：待接单 橙 `#FF9500` · 已接单 蓝 `#007AFF` · 进行中 金 · 已完成 绿 `#34C759` · 已取消 灰

## 文案
所有文案只在 `shared/strings.json` 维护（顺序：中文、英文、马来文），然后运行：

```bash
python3 tools/gen_strings.py
```

会同时生成 Android `res/values*/strings.xml` 和 iOS `*.lproj/Localizable.strings`。
