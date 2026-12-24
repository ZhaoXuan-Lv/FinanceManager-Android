# FinanceManager 个人记账 App

> 当前版本：**1.2.4**（versionCode 10）  
> 📱 **下载 APK**：<https://github.com/ZhaoXuan-Lv/FinanceManager-Android/releases/latest>

一个包含 **Android 客户端**（`app/`）与 **独立云备份后端**（`server/`，Spring Boot + MySQL）的个人记账项目：记录收入 / 支出、设置月度预算、查看分类统计图表、搜索历史记录，并支持 CSV 数据导入导出、深色模式与多币种符号设置。

> 开发者：吕赵轩  
> 特别致谢：刘泉灵（原版本合作开发）

## 功能

- **记账**：收入 / 支出两类记录，填写金额、分类、日期、标题
- **首页**：本月收入 / 支出 / 结余，月度预算设置与日均预算、预算提醒
- **明细**：记录列表、关键词搜索、按日期排序、查看详情、编辑、删除
- **统计**：按日 / 月 / 年切换维度，收入与支出分类柱状图、分类占比（MPAndroidChart）
- **设置**：跟随系统 / 浅色 / 深色主题，货币符号（CNY、USD、EUR、GBP、JPY、KRW、HKD）
- **界面 / 平板自适应**：浅色与深色两套舒适色板（中性正文色 + 低饱和蓝色强调）；统一卡片圆角、间距和矢量图标；四个主页面共用居中标题 MaterialToolbar + 1dp 细分隔线（平板顶栏/底栏铺满宽度）；`sw600dp` 竖屏内容居中限宽 900dp、登录页 520dp 窄栏；`sw600dp-land` 横屏内容铺满宽度、紧凑间距 + 240dp 图表高度，宽屏历史记录 3 列网格
- **数据管理**：本地导出数据 / 本地导入数据（CSV）、清除本地数据、清除云端数据、关于与帮助。Android 10+ 导出到应用专属 Documents/Exports 并调起系统分享，导入用系统文件选择器，无需存储权限；仅 Android 9 及以下才会申请旧存储权限
- **数据层**：Room 持久化 + Repository + ViewModel + LiveData；首次启动会把旧版 SharedPreferences 中的记录自动迁移到 Room
- **云账号**：登录 / 注册 / 退出登录；登录态用随机 Bearer token，服务端只保存 token 的 SHA-256，30 天过期
- **云同步**：把云端和本机记录按 ID 合并（同 ID 以本机为准，两边独有的记录都保留，只增不丢），再把合并后的完整数据写回两边；预算一并同步，本机未设置（0）不会覆盖云端已设置的预算；登录成功时提醒可立即合并

## 技术栈

| 类别 | 内容 |
|---|---|
| 语言 | Java（source / target 24） |
| JDK | JDK 25（运行 Gradle） |
| Android | minSdk 24、targetSdk 34、compileSdk 34 |
| 构建 | Gradle 9.9.4（wrapper）、Android Gradle Plugin 9.5.3、Kotlin DSL 配置 |
| UI | Fragment + ViewBinding + Material Components、RecyclerView、BottomNavigationView；矢量图标、`dimens` 设计 token、`layout-sw600dp` 平板适配 |
| 图表 | MPAndroidChart 3.1.0 |
| 记录存储 | Room 2.6.1（SQLite）+ Repository + ViewModel + LiveData |
| 设置存储 | SharedPreferences（预算、主题、货币设置） |
| 云端通信 | `HttpURLConnection` + `org.json`，Bearer token；云账号保存在 `cloud_session` SharedPreferences（只存 token / 用户名） |
| 云备份后端 | 本仓库 `server/`：Spring Boot 3.3.5 + MyBatis + MySQL 8；独立数据库 `financemanager`、独立 Docker Compose 服务，宿主机端口 8081 |
| 测试 | JUnit 4：Record 解析、RecordStats 金额统计等 5 个单元测试 |
| CI | GitHub Actions：push / PR 到 main 自动 `./gradlew assembleDebug` 并上传 APK 产物 |

## 更新记录

版本历史与详细改动见 [docs/更新记录.md](docs/更新记录.md)。

## 云账号与云端备份

后端地址：`http://123.206.214.136:8081`。服务端代码就在本仓库的 [server/](server/README.md) 目录里，是独立的 Spring Boot + MySQL 服务，有自己的数据库 `financemanager` 和 Docker Compose 配置。

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/finance/auth/register` | 注册并返回 token |
| POST | `/api/finance/auth/login` | 登录并返回 token |
| POST | `/api/finance/auth/logout` | 注销当前 token |
| GET | `/api/finance/auth/me` | 当前登录用户（需要 `Authorization: Bearer <token>`） |
| GET | `/api/finance/backup` | 读取当前账号的备份；没有备份时 `data` 为 `null` |
| PUT | `/api/finance/backup` | 上传本机全量备份，服务端与云端已有 records 按 id 合并后保存，返回合并后的完整备份，body 为 `{"payload":"<JSON 字符串>"}` |
| DELETE | `/api/finance/backup` | 清除当前账号的云端备份，不影响账号和本机记录 |

备份 JSON（`version: 1`）包含：所有 `records`（id、title、amount、category、date、type）、`settings.monthlyBudget`、`settings.themeMode`、`settings.currencyCode`。点「云同步」时服务端把本机 records 与云端已有 records 按 id 合并：同 id 以本机为准，云端旧独有保留、本机新独有追加；没有有效 id 的记录按内容去重；其他 settings 用本机，但本机 monthlyBudget 为 0（未设置）时保留云端已有的正预算，只有本机填了正数预算才覆盖。合并后的完整数据返回 App 并写回本机（Room 全部记录 + 设置）。因为是“只合并、不删除”，本机删除的记录之后同步时可能从云端补回来。清除云端数据只删当前账号的云端备份，不影响账号和本机。

> 安全说明：云账号密码用 BCrypt 存储，登录 token 服务端只存 SHA-256，备份接口必须带 token；但当前后端使用 HTTP 8081 端口，`AndroidManifest.xml` 为兼容部署开启了 `usesCleartextTraffic`。正式对外使用前应改为 HTTPS，避免密码 / token 明文传输。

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
├─ server/                                  # 独立云备份后端（Spring Boot + MySQL）
│  ├─ src/main/java/com/financemanager/server/
│  ├─ db/init.sql                           # financemanager 库 + 3 张表
│  ├─ docker-compose.yml                    # 独立 MySQL + 后端，8081 端口
│  └─ README.md                             # 后端接口与部署说明
├─ .github/workflows/android.yml            # CI：构建 Debug APK
├─ docs/更新记录.md                          # 版本历史与详细改动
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

### 云备份后端

后端可以单独用 Docker Compose 启动（需要 Docker Compose v2）：

```bash
cd server
cp .env.example .env
# 编辑 .env：把 MYSQL_ROOT_PASSWORD、DB_PASSWORD 换成自己的强密码
docker compose up -d --build
```

- 后端地址：`http://localhost:8081`
- 首次启动自动执行 `server/db/init.sql`，创建 `financemanager` 数据库和 3 张表
- Android 的 API 地址在 `app/src/main/java/com/lzx/financemanager/cloud/CloudApiClient.java` 的 `BASE_URL`；部署到自己的服务器时修改这里
- 更详细的接口说明见 [server/README.md](server/README.md)

## 许可证

本项目采用 **PolyForm Noncommercial License 1.0.0**：

- 可以用于学习、个人使用、面试展示等**非商业用途**
- 未经作者书面许可，**禁止商业使用、二次售卖、打包上架**
- 详见 [LICENSE](LICENSE)

Copyright (c) 2026 吕赵轩

## 致谢

感谢 **刘泉灵** 在原协作版本中的合作与贡献。
