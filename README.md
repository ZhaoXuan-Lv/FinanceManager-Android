# FinanceManager 个人记账 App

一个 Android 原生记账应用：记录收入 / 支出、设置月度预算、查看分类统计图表、搜索历史记录，并支持 CSV 数据导入导出、深色模式与多币种符号设置。

> 开发者：吕赵轩  
> 特别致谢：刘泉灵（原版本合作开发）

## 功能

- **记账**：收入 / 支出两类记录，填写金额、分类、日期、标题
- **首页**：本月收入 / 支出 / 结余，月度预算设置与日均预算、预算提醒
- **明细**：记录列表、关键词搜索、按日期排序、查看详情、删除
- **统计**：按日 / 月 / 年切换维度，收入与支出分类柱状图、分类占比（MPAndroidChart）
- **设置**：跟随系统 / 浅色 / 深色主题，货币符号（CNY、USD、EUR、GBP、JPY、KRW、HKD）
- **数据管理**：CSV 导出 / 导入、清空全部数据、关于与帮助
- **数据层**：Room 持久化 + Repository + ViewModel + LiveData；首次启动会把旧版 SharedPreferences 中的记录自动迁移到 Room

## 技术栈

| 类别 | 内容 |
|---|---|
| 语言 | Java（source / target 24） |
| JDK | JDK 25（运行 Gradle） |
| Android | minSdk 24、targetSdk 34、compileSdk 34 |
| 构建 | Gradle 9.9.4（wrapper）、Android Gradle Plugin 9.5.3、Kotlin DSL 配置 |
| UI | Fragment + ViewBinding + Material Components、RecyclerView、BottomNavigationView |
| 图表 | MPAndroidChart 3.1.0 |
| 记录存储 | Room 2.6.1（SQLite）+ Repository + ViewModel + LiveData |
| 设置存储 | SharedPreferences（预算、主题、货币设置） |
| 测试 | JUnit 4：Record 解析、RecordStats 金额统计等 5 个单元测试 |
| CI | GitHub Actions：push / PR 到 main 自动 `./gradlew assembleDebug` 并上传 APK 产物 |

## 2026.12 升级内容

- 记录从 SharedPreferences 的字符串集合迁移到 Room 数据库；保留旧数据、原 ID
- 新增 `RecordRepository`、`RecordViewModel`，首页 / 明细 / 统计 / 更多页面统一观察 Room 的 LiveData，数据变化自动刷新
- 新增 `RecordStats` 纯 Java 统计工具与单元测试
- 构建链升级到 Gradle 9.9.4 + AGP 9.5.3，Gradle 使用 JDK 25
- 移除失效的第三方 JitPack 镜像，改用官方 `jitpack.io`

## 项目结构

```
FinanceManager/
├─ app/src/main/java/com/lzx/financemanager/
│  ├─ activity/MainActivity.java            # 主界面 + 底部导航
│  ├─ fragment/                             # 首页、记账、明细、统计、更多
│  ├─ adapter/RecordAdapter.java            # 记录列表适配器
│  ├─ data/AppDatabase.java                 # Room 数据库
│  ├─ data/RecordDao.java                   # Room DAO
│  ├─ data/RecordRepository.java            # 仓库 + SharedPreferences → Room 一次性迁移
│  ├─ viewmodel/RecordViewModel.java        # 共享 ViewModel（LiveData）
│  ├─ model/Record.java                     # Room 实体（收入/支出记录）
│  ├─ utils/CurrencyUtils.java              # 货币符号与金额格式化
│  └─ utils/RecordStats.java                # 金额统计工具
├─ app/src/main/res/                        # 布局、drawable、颜色、主题（含深色）
├─ app/src/test/                            # JUnit 单元测试
├─ .github/workflows/android.yml            # CI：构建 Debug APK
└─ gradle/libs.versions.toml                # 依赖版本目录
```

## 运行

1. 用 Android Studio 打开 FinanceManager 目录，等待 Gradle 同步完成
2. Gradle JDK 选 **JDK 25**，Android SDK 需要 **Platform 34** 和对应 Build-Tools
3. 选择 `app` 运行配置，连接模拟器 / 真机运行

也可以命令行打包：

```bash
./gradlew assembleDebug
# 产物：app/build/outputs/apk/debug/app-debug.apk

./gradlew testDebugUnitTest
```

## 许可证

本项目采用 **PolyForm Noncommercial License 1.0.0**：

- 可以用于学习、个人使用、面试展示等**非商业用途**
- 未经作者书面许可，**禁止商业使用、二次售卖、打包上架**
- 详见 [LICENSE](LICENSE)

Copyright (c) 2026 吕赵轩

## 致谢

感谢 **刘泉灵** 在原协作版本中的合作与贡献。
