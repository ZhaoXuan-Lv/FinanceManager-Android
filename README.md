# FinanceManager 个人记账 App

> 当前版本：**1.1.0**（versionCode 2）

一个 Android 原生记账应用：记录收入 / 支出、设置月度预算、查看分类统计图表、搜索历史记录，并支持 CSV 数据导入导出、深色模式与多币种符号设置。

> 开发者：吕赵轩  
> 特别致谢：刘泉灵（原版本合作开发）

## 功能

- **记账**：收入 / 支出两类记录，填写金额、分类、日期、标题
- **首页**：本月收入 / 支出 / 结余，月度预算设置与日均预算、预算提醒
- **明细**：记录列表、关键词搜索、按日期排序、查看详情、编辑、删除
- **统计**：按日 / 月 / 年切换维度，收入与支出分类柱状图、分类占比（MPAndroidChart）
- **设置**：跟随系统 / 浅色 / 深色主题，货币符号（CNY、USD、EUR、GBP、JPY、KRW、HKD）
- **数据管理**：CSV 导出 / 导入、清空全部数据、关于与帮助
- **数据层**：Room 持久化 + Repository + ViewModel + LiveData；首次启动会把旧版 SharedPreferences 中的记录自动迁移到 Room
- **云账号**：登录 / 注册 / 退出登录，独立于二手平台账号；登录态用随机 Bearer token，服务端只保存 token 的 SHA-256，30 天过期
- **云端备份 / 恢复**：登录后一键备份**全部记账记录 + 月度预算 + 主题 + 货币设置**为 JSON；恢复前弹窗确认，覆盖当前数据后回到首页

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
| 云端通信 | `HttpURLConnection` + `org.json`，Bearer token；云账号保存在 `cloud_session` SharedPreferences（只存 token / 用户名） |
| 测试 | JUnit 4：Record 解析、RecordStats 金额统计等 5 个单元测试 |
| CI | GitHub Actions：push / PR 到 main 自动 `./gradlew assembleDebug` 并上传 APK 产物 |

## 2026.12 升级内容

- 记录从 SharedPreferences 的字符串集合迁移到 Room 数据库；保留旧数据、原 ID
- 新增 `RecordRepository`、`RecordViewModel`，首页 / 明细 / 统计 / 更多页面统一观察 Room 的 LiveData，数据变化自动刷新
- 新增 `RecordStats` 纯 Java 统计工具与单元测试
- 构建链升级到 Gradle 9.9.4 + AGP 9.5.3，Gradle 使用 JDK 25
- 移除失效的第三方 JitPack 镜像，改用官方 `jitpack.io`
- 新增 `LoginActivity` 登录 / 注册页面、`CloudApiClient` 网络层、`CloudSession` 登录态、`BackupPayload` 全量备份编解码
- 「更多」页新增「☁️ 云备份账号」卡片；「备份数据 / 恢复数据」接上真实云端接口
- 后端在同作者的 [secondhand-platform](https://github.com/ZhaoXuan-Lv/secondhand-platform) Spring Boot 服务中增加独立的 FinanceManager 账号 / 登录令牌 / 备份三张表

### v1.1.0 UI 与体验完善

- 版本号升级为 `1.1.0`（versionCode 2），更多页 / 关于 / 反馈邮件里的版本号统一从安装包读取
- 重新设计登录 / 注册页：卡片式表单、返回按钮、密码显示 / 隐藏、功能说明与账号独立性提示
- 「更多」页云账号卡片增加状态副标题（未登录提示登录，已登录显示上次备份时间）
- 「关于」与「使用帮助」更新为真实功能说明，补充登录注册、云备份 / 恢复、Room 数据层等内容
- 记录支持编辑：历史页详情 / 删除弹窗都可以进入编辑，回填原类型、金额、分类、日期、备注，保存时按原 ID 更新并返回历史页
- 去掉「设置 → 数据管理（开发中）」无效入口
- 首页在“本月结余 = 预算剩余”时不再重复显示两条内容相同的预算警告

## 云账号与云端备份

后端地址：`http://123.206.214.136`（与二手平台同一个 Spring Boot 服务）。本仓库是 Android 客户端；服务端接口在 [secondhand-platform](https://github.com/ZhaoXuan-Lv/secondhand-platform) 中，数据库升级脚本为 `db/finance-upgrade.sql`。

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/finance/auth/register` | 注册并返回 token |
| POST | `/api/finance/auth/login` | 登录并返回 token |
| POST | `/api/finance/auth/logout` | 注销当前 token |
| GET | `/api/finance/auth/me` | 当前登录用户（需要 `Authorization: Bearer <token>`） |
| GET | `/api/finance/backup` | 读取当前账号的备份；没有备份时 `data` 为 `null` |
| PUT | `/api/finance/backup` | 保存 / 覆盖当前账号的全量备份，body 为 `{"payload":"<JSON 字符串>"}` |

备份 JSON（`version: 1`）包含：所有 `records`（id、title、amount、category、date、type）、`settings.monthlyBudget`、`settings.themeMode`、`settings.currencyCode`。恢复时先解析并校验版本，再弹窗说明备份时间 / 记录数；用户确认后用备份替换 Room 全部记录并恢复以上设置。

> 安全说明：云账号密码用 BCrypt 存储，登录 token 服务端只存 SHA-256，备份接口必须带 token；但当前云服务器只开放 HTTP 80，`AndroidManifest.xml` 为兼容演示开启了 `usesCleartextTraffic`。正式对外使用前应改为 HTTPS，避免密码 / token 明文传输。

## 项目结构

```
FinanceManager/
├─ app/src/main/java/com/lzx/financemanager/
│  ├─ activity/MainActivity.java            # 主界面 + 底部导航
│  ├─ activity/LoginActivity.java           # 云备份账号登录 / 注册
│  ├─ fragment/                             # 首页、记账、明细、统计、更多
│  ├─ adapter/RecordAdapter.java            # 记录列表适配器
│  ├─ cloud/CloudApiClient.java             # 云账号 / 备份 API 客户端
│  ├─ cloud/CloudSession.java               # token / 用户名本地保存
│  ├─ cloud/BackupPayload.java              # 全量备份 JSON 编解码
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
