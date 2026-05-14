# 问题诊断与踩坑指南

> 本文档汇总了部署和运行过程中遇到的常见问题及解决方案。部署前建议先通读一遍，尤其是 Hive 部分。

---

## 通用经验

### 1. 权限问题是最大的坑

- **MySQL 必须用 `mysql:mysql` 所有者** — 数据目录、日志目录、安装目录都要 `chown -R mysql:mysql`，建议用 root 执行 `mysqld --initialize`
- **所有大数据组件都用 `hadoop` 用户运行** — 不要用 root 启动 Hadoop、Hive、Redis 等
- **开发环境建议直接关闭 SELinux**：
  ```bash
  sudo setenforce 0  # 临时关闭
  # 永久关闭：修改 /etc/selinux/config 中的 SELINUX=disabled
  ```
- **防火墙也要关闭**：
  ```bash
  sudo systemctl stop firewalld
  sudo systemctl disable firewalld
  ```

### 2. 日志文件是救命稻草

所有服务出错，第一时间看日志。

- **MySQL 特殊**：配置了 `log-error` 后，初始化的临时密码不会显示在屏幕上，要去日志里找：
  ```bash
  sudo cat /opt/bigdata/logs/mysql/mysql-error.log | grep "A temporary password"
  ```

### 3. 网络访问三步走

1. 进程是否启动（`jps` / `ps`）
2. 端口是否监听（`netstat -tlnp`）
3. 防火墙是否关闭（`systemctl status firewalld`）

### 4. YARN Web UI 必须配置绑定 0.0.0.0

否则默认只绑定 127.0.0.1，外部无法访问：
```xml
<property>
    <name>yarn.resourcemanager.webapp.address</name>
    <value>0.0.0.0:8088</value>
</property>
```

### 5. VMware 网络访问问题

- **NAT 模式**：需要配置端口转发，或者直接改用桥接模式
- **桥接模式**（推荐）：虚拟机会获得独立 IP，宿主机可直接访问

---

## Hive 重点提醒（坑最多）

Hive 1.x + Hadoop 2.x 组合是出了名的坑多：

| 坑点 | 出现概率 | 解决方案位置 |
|------|---------|-------------|
| jline 版本冲突 | 100% | [HIVE_DEPLOYMENT.md > 坑点 2](HIVE_DEPLOYMENT.md#坑点-2jline-版本冲突---found-class-jlineterminal-but-interface-was-expected) |
| `${system:java.io.tmpdir}` 未解析 | 100% | [HIVE_DEPLOYMENT.md > 坑点 3](HIVE_DEPLOYMENT.md#坑点-3系统变量未解析---relative-path-in-absolute-uri) |
| MySQL hive@localhost 用户缺失 | 80% | [HIVE_DEPLOYMENT.md > 坑点 1](HIVE_DEPLOYMENT.md#坑点-1mysql-连接错误---access-denied-for-user-hivelocalhost) |

**建议**：部署 Hive 前先通读 [HIVE_DEPLOYMENT.md](HIVE_DEPLOYMENT.md) 中的踩坑点部分。

---

## MySQL 表不存在错误

### 错误信息
```
java.sql.BatchUpdateException: Table 'userprofile.user_tag' doesn't exist
```

### 原因

MySQL 数据库 `userprofile` 或表 `user_tag`、`user_consume_predict` 尚未创建。

### 解决方案

#### 步骤 1：执行初始化 SQL

```bash
# 在虚拟机上
mysql -u root -p < sql/mysql/init_tables.sql
```

#### 步骤 2：手动创建（可选）

```sql
-- 登录 MySQL
mysql -u root -p

CREATE DATABASE IF NOT EXISTS userprofile DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE userprofile;

CREATE TABLE IF NOT EXISTS user_tag (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    user_name VARCHAR(128) COMMENT '用户名称',
    age INT COMMENT '年龄',
    age_level VARCHAR(32) COMMENT '年龄分层',
    gender VARCHAR(16) COMMENT '性别',
    active_level VARCHAR(32) COMMENT '活跃等级',
    total_amount DOUBLE COMMENT '总消费金额',
    consume_level VARCHAR(32) COMMENT '消费等级',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户标签表';

CREATE TABLE IF NOT EXISTS user_consume_predict (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    user_id VARCHAR(64) NOT NULL COMMENT '用户ID',
    predict_result INT COMMENT '预测结果',
    predict_probability DOUBLE COMMENT '预测概率',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户消费能力预测表';

-- 验证
SHOW TABLES;
DESC user_tag;
DESC user_consume_predict;
```

#### 步骤 3：验证

```bash
curl http://localhost:8081/api/userprofile/tag/user_001
```

---

## Hive Metastore 数据库初始化失败

### 错误信息
```
ERROR Schema: Failed initialising database.
Failed to start database 'metastore_db' with class loader
org.apache.spark.sql.hive.client.IsolatedClientLoader
```

### 原因

Spark 使用 Hive 时，默认尝试使用本地 Derby 数据库作为 Metastore，但该数据库可能被锁定或损坏。

### 方案 A：清理 Derby Metastore（本地测试推荐）

1. 停止所有 Spark 和 Hive 进程
2. 删除旧的 metastore_db 目录：
   ```bash
   rm -rf metastore_db derby.log
   ```
3. 重新运行 Spark 程序，让它自动创建新的 Metastore

### 方案 B：使用 MySQL 作为 Hive Metastore（生产推荐）

1. 创建 Hive 的 MySQL 数据库和用户：
   ```sql
   mysql -u root -p
   CREATE DATABASE IF NOT EXISTS hive DEFAULT CHARACTER SET utf8;
   CREATE USER IF NOT EXISTS 'hive'@'localhost' IDENTIFIED BY 'hive123';
   GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'localhost';
   FLUSH PRIVILEGES;
   ```

2. 初始化 Hive Metastore 架构：
   ```bash
   schematool -dbType mysql -initSchema
   ```

3. 验证：
   ```bash
   hive -e "SHOW DATABASES;"
   ```

### 方案 C：让 Spark 不使用 Hive Metastore（临时方案）

修改代码不使用 `HiveContext`，改用普通的 `SQLContext`。本项目中需要 Hive 管理数仓表，建议使用方案 A 或 B。

### 方案 D：确保 Hive 配置文件正确放置

Spark 需要能找到 Hive 的配置文件：
```bash
# 检查
ls -la $HIVE_HOME/conf/hive-site.xml

# 如果没有，复制
cp config/hive/hive-site.xml $HIVE_HOME/conf/

# 确保 spark-env.sh 中有
export HIVE_CONF_DIR=$HIVE_HOME/conf
```

---

## HDFS 权限错误

### 错误信息
```
Permission denied: user=xxx, access=WRITE, inode="/user/xxx"
```

### 解决方案
```bash
hdfs dfs -mkdir -p /user/hive/warehouse
hdfs dfs -chmod -R 755 /user/hive/warehouse
hdfs dfs -chown -R hadoop:hadoop /user/hive/warehouse
```

---

## Redis 连接失败

### 错误信息
```
Unable to connect to Redis
```

### 解决方案

1. 检查 Redis 是否启动：`redis-cli ping`
2. 检查密码配置：`config get requirepass`
3. 检查 Spring Boot 中 `application.yml` 的 Redis 配置
4. 检查防火墙：`sudo systemctl stop firewalld`

---

## 综合修复步骤

如果同时遇到多个问题，按以下顺序操作：

1. **初始化 MySQL 数据库**：`mysql -u root -p < sql/mysql/init_tables.sql`
2. **清理 Hive Metastore**：`rm -rf metastore_db derby.log`
3. **初始化 Hive Metastore（MySQL）**：
   ```bash
   mysql -u root -p <<EOF
   CREATE DATABASE IF NOT EXISTS hive DEFAULT CHARACTER SET utf8;
   CREATE USER IF NOT EXISTS 'hive'@'localhost' IDENTIFIED BY 'hive123';
   GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'localhost';
   FLUSH PRIVILEGES;
   EOF
   schematool -dbType mysql -initSchema
   ```
4. **按顺序运行数据流水线**：Kafka 生产者 → 消费者 → ETL → SVM 模型 → Spring Boot → XXL-Job

---

## 快速检查清单

- [ ] MySQL 数据库 `userprofile` 是否存在
- [ ] MySQL 表 `user_tag` 和 `user_consume_predict` 是否存在
- [ ] Hive Metastore 数据库是否正常（MySQL 或 Derby）
- [ ] HDFS 目录 `/user/hive/warehouse` 是否存在且有权限
- [ ] Kafka 是否正常运行
- [ ] Redis 是否正常运行
- [ ] Spark 可以正常连接 Hive
- [ ] 所有组件在 `hadoop` 用户下运行
- [ ] 防火墙和 SELinux 已关闭

---

## 最佳实践

1. **先看文档后操作** — 部署每个组件前，先看完对应文档的全部内容，特别是踩坑点部分
2. **遇到错误先看日志** — 不要乱猜，错误信息都在日志里
3. **环境变量生效** — 修改 `~/.bashrc` 后，一定要执行 `source ~/.bashrc`
4. **配置修改后要重启服务** — 很多人改了配置忘了重启
5. **不要用 root 运行大数据组件** — 全部在 `hadoop` 用户下操作

---

> 最后更新：2026-05-14 | 环境：CentOS 7.9, VMware Workstation
