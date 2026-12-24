# FinanceManager 后端

FinanceManager 的独立云服务：提供账号注册 / 登录和全量数据备份 / 恢复接口，不依赖其他业务后端。

- Spring Boot 3.3.5 + MyBatis + MySQL 8
- Java 21
- 服务端口：8080（容器映射到宿主机 8081）
- 独立数据库：`financemanager`

## 数据表

| 表 | 用途 |
|---|---|
| `t_finance_user` | 用户账号，密码 BCrypt |
| `t_finance_session` | 登录令牌（只存 SHA-256），30 天过期 |
| `t_finance_backup` | 每个账号一条累计合并后的全量备份 JSON，记录 `updated_at`（北京时间） |

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/finance/auth/register` | 注册，返回 token |
| POST | `/api/finance/auth/login` | 登录，返回 token |
| POST | `/api/finance/auth/logout` | 注销当前 token |
| GET | `/api/finance/auth/me` | 当前登录用户 |
| GET | `/api/finance/backup` | 读取当前账号的累计备份 |
| PUT | `/api/finance/backup` | 上传本机全量备份，按记录 id 与云端已有备份合并后保存，返回合并结果 |
| DELETE | `/api/finance/backup` | 清除当前账号的云端备份，不影响账号和本机记录 |

除注册 / 登录外，接口都需要 `Authorization: Bearer <token>`。

## Docker Compose 运行

```bash
cp .env.example .env
# 修改 .env 里的 MYSQL_ROOT_PASSWORD 和 DB_PASSWORD
docker compose up -d --build
```

- 首次启动会自动执行 `db/init.sql` 建库建表
- 宿主机 8081 → 后端 8080；MySQL 只在 Compose 内部网络，不暴露端口
- 当前线上地址：`http://123.206.214.136:8081`

## 数据格式

`PUT /api/finance/backup` 的请求体：

```json
{"payload": "{\"version\":1,\"records\":[],\"settings\":{}}"}
```

`payload` 是客户端生成的 JSON 字符串，包含全部记账记录与预算 / 主题 / 货币设置，当前版本为 1。

## 合并规则

- `records` 按 `id` 合并：同一个 id 以本次上传为准；云端旧备份独有的记录保留，本次上传独有的记录追加
- 没有有效 id 的记录按内容（title / amount / category / date / type）去重
- 其他 `settings` 以本次上传为准；但 `monthlyBudget` 为 0（未设置）时不会覆盖云端已有的正预算，上传正数预算时才覆盖
- 合并结果仍保存在 `t_finance_backup` 的同一行，不创建历史版本
- 因为只合并、不删除，本机删除的记录不会从云端删除，之后恢复时可能再次补回本机
