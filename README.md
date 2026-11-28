# 3万天 · ThirtyThousandDays

> 人生不过三万天，开心一天是一天。

一只 Wear OS 手表应用：填上生日，看看今天是人生里的第几天、正走在第几个历程。

![主界面](docs/screenshot-main.png)

## 功能

- 生日选择（年 / 月 / 日逐项调整），数据只保存在本机
- 人生第 N 天、已走过百分比、剩余天数、距下次生日
- 每十年一个「历程」：童蒙 · 志学 · 弱冠 · 而立 · 不惑 · 知天命 · 耳顺 · 从心 · 耄耋
- 300 格人生格子（1 格 = 100 天），当前格呼吸缩放 + 明暗闪烁
- 6 套主题色：星蓝 / 薄荷 / 蜜桃 / 薰衣草 / 琥珀 / 樱粉
- 自动识别圆屏 / 方屏，也可在设置里手动切换
- 下拉回弹、右侧滚动指示、页脚文案每次打开轮换
- 设置：修改生日日期、切换屏幕形状、检查更新、赞赏、主题色、关于
- 关于页：应用图标、版本号、简介、作者

## 检查更新

应用内「设置 → 检查更新」会读取本仓库的 Releases 最新版本号与安装包，发现新版本可直接下载安装（走系统 PackageInstaller）。

发布新版本时，在 GitHub 建一个 `vX.Y.Z` 的 release 并附上 APK 即可。

## 构建

不依赖 Gradle，命令行直接打包（aapt2 + javac + d8 + apksigner）：

```bash
bash build.sh
# 产物：dist/3wantian.apk
```

需要：

- JDK 8+
- Android SDK `platforms/android-28/android.jar`
- `build-tools`（`aapt2` / `zipalign` / `apksigner`，以及 `lib/d8.jar`）

首次打包会自动生成 `keystore.jks`，已加入 `.gitignore`，请勿提交。

## 版本

- versionName `1.0.0`
- versionCode `100`
- minSdk 26 / targetSdk 27，Wear OS

## 包名

```
com.YukioZola.ThirtyThousandDays
```

## 项目结构

```
AndroidManifest.xml
build.sh                 # 一键打包脚本
make_icon.py             # 生成圆形日历图标（Pillow）
res/                     # 图标与主题
src/com/YukioZola/ThirtyThousandDays/MainActivity.java
docs/                    # 截图
```

界面全部用原生 View + Canvas 绘制，没有第三方依赖。

## 许可

MIT © YukioZola
