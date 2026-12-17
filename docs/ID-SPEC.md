# Golux 唯一 ID 规范 / Unique ID spec

每个 **客户、司机、公司、平台 Admin、订单** 都有一个全局唯一、不重复的 ID。

```
PREFIX-TTTTTTTRRRC          例：DRV-01TYHYJVPKK
```

| 部分 | 长度 | 含义 |
|---|---|---|
| `PREFIX` | 3 | `CUS` 客户 · `DRV` 司机 · `COM` 公司 · `ADM` 平台 Admin · `ORD` 订单 |
| `T` | 7 | 自 2025-01-01T00:00:00Z 起的秒数，Crockford Base32（可用约 1000 年，按时间排序） |
| `R` | 3 | 安全随机数，Crockford Base32（同一前缀每秒 32,768 个） |
| `C` | 1 | 校验位：`Σ(字符值 × 位置) mod 32`，覆盖 PREFIX + 正文，用于发现手输错误 |

- 字母表：`0123456789ABCDEFGHJKMNPQRSTVWXYZ`（去掉易混淆的 I L O U）。
- 搜索时会自动大写，并把 `O→0`、`I/L→1`，用户可以不输入 `-`。
- 两端实现完全一致：`android/.../core/GoluxId.kt`、`ios/Golux/Core/GoluxID.swift`，并用同一组测试向量 `ORD-01XAK40C1SG` 交叉验证。

## 唯一性保证

客户端生成的 ID 只在本次会话内去重（内存登记表）。**真正的唯一性由数据库保证**，上线后 ID 应由服务端签发或校验：

```sql
create table customers (id text primary key check (id ~ '^CUS-[0-9A-HJKMNP-TV-Z]{11}$'), ...);
create table drivers   (id text primary key check (id ~ '^DRV-[0-9A-HJKMNP-TV-Z]{11}$'), company_id text references companies(id), ...);
create table companies (id text primary key check (id ~ '^COM-[0-9A-HJKMNP-TV-Z]{11}$'), ...);
create table admins    (id text primary key check (id ~ '^ADM-[0-9A-HJKMNP-TV-Z]{11}$'), ...);
create table orders    (id text primary key check (id ~ '^ORD-[0-9A-HJKMNP-TV-Z]{11}$'), ...);
```

插入时如遇主键冲突（概率极低），服务端重新生成一次即可。
