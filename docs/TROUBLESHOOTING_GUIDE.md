# 问题诊断和解决方案指南

## 概述

本文档记录了大数据用户画像项目开发过程中常见问题的解决方案。

---

## 问题 1：MySQL 表不存在错误

### 错误信息
```
java.sql.BatchUpdateException: Table 'userprofile.user_tag' doesn't exist
```

### 问题原因
MySQL 数据库 `userprofile` 或表 `user_tag`、`user_consume_predict` 尚未创建。

### 解决方案

#### 步骤 1：初始化 MySQL 数据库和表

在 Windows 上使用命令行：
```bash
cd d:\bigdata-project\bigdata-tech-hadoop
mysql -u root -p < sql\mysql\init_tables.sql
```

或者在 Linux 虚拟机上：
```bash
cd /opt/bigdata/bigdata-tech-hadoop
mysql -u root -p < sql/mysql/init_tables.sql
```

#### 步骤 2：手动创建（可选）

如果上面的脚本不行，也可以手动执行 SQL：

```sql
-- 登录 MySQL
mysql -u root -p

-- 执行以下 SQL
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

-- 验证表创建
SHOW TABLES;
DESC user_tag;
DESC user_consume_predict;
```

#### 步骤 3：验证

启动 Spring Boot 应用，访问接口测试：
```bash
curl http://localhost:8081/api/userprofile/tag/user_001
```

---

## 问题 2：Hive Metastore 数据库初始化失败

### 错误信息
```
ERROR Schema: Failed initialising database.
Failed to start database 'metastore_db' with class loader
org.apache.spark.sql.hive.client.IsolatedClientLoader
```

### 问题原因
Spark 使用 Hive 时，默认尝试使用本地的 Derby 数据库作为 Metastore，但该数据库可能被锁定或损坏。

### 解决方案

#### 方案 A：清理并重新初始化 Derby Metastore（推荐用于本地测试）

1. 停止所有正在运行的 Spark 和 Hive 进程

2. 删除旧的 metastore_db 目录：
```bash
# Linux
rm -rf metastore_db
rm -f derby.log

# Windows
rmdir /s /q metastore_db
del /f derby.log
```

3. 重新运行 Spark 程序，让它自动创建新的 Metastore

#### 方案 B：使用 MySQL 作为 Hive Metastore（推荐用于生产环境）

如果已配置 Hive 使用 MySQL（查看 `config/hive/hive-site.xml`），需要：

1. 创建 Hive 的 MySQL 数据库和用户：
```sql
-- 以 root 用户登录 MySQL
mysql -u root -p

-- 创建数据库和用户
CREATE DATABASE IF NOT EXISTS hive DEFAULT CHARACTER SET utf8;
CREATE USER IF NOT EXISTS 'hive'@'localhost' IDENTIFIED BY 'hive123';
GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'localhost';
FLUSH PRIVILEGES;
```

2. 初始化 Hive Metastore 架构：
```bash
# 进入 Hive 安装目录
cd $HIVE_HOME

# 初始化 schema（Hive 1.x）
schematool -dbType mysql -initSchema

# 或者（Hive 2.x+）
schematool -dbType mysql -initSchema
```

3. 验证：
```bash
# 启动 Hive CLI
hive

# 查看数据库
SHOW DATABASES;
```

#### 方案 C：让 Spark 不使用 Hive Metastore（临时方案）

如果只需要简单的 Spark SQL 功能，可以修改代码不使用 `HiveContext`，改用普通的 `SQLContext`。

但在本项目中需要 Hive 来管理数仓表，所以建议使用方案 A 或 B。

#### 方案 D：确保 Hive 配置文件正确放置

Spark 需要能找到 Hive 的配置文件：

```bash
# 检查是否有 hive-site.xml
ls -la $HIVE_HOME/conf/hive-site.xml

# 如果没有，从项目配置目录复制
cp /opt/bigdata/bigdata-tech-hadoop/config/hive/hive-site.xml $HIVE_HOME/conf/
```

确保 Spark 可以找到 Hive 配置：
```bash
# 在 spark-env.sh 中添加
export HIVE_CONF_DIR=$HIVE_HOME/conf
```

---

## 问题 3：同时解决以上两个问题的完整步骤

如果你同时遇到了这两个问题，按以下顺序操作：

### 第 1 步：初始化 MySQL 数据库（用于 Spring Boot）
```bash
mysql -u root -p < sql/mysql/init_tables.sql
```

### 第 2 步：清理 Hive Metastore（Derby）
```bash
# 删除旧的 Metastore
rm -rf metastore_db derby.log
```

### 第 3 步：初始化 Hive Metastore（MySQL）
```bash
# 创建 Hive 的 MySQL 数据库
mysql -u root -p <<EOF
CREATE DATABASE IF NOT EXISTS hive DEFAULT CHARACTER SET utf8;
CREATE USER IF NOT EXISTS 'hive'@'localhost' IDENTIFIED BY 'hive123';
GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'localhost';
FLUSH PRIVILEGES;
EOF

# 初始化 Hive schema
schematool -dbType mysql -initSchema
```

### 第 4 步：按顺序运行程序
1. 先运行 Kafka 生产者生成数据
2. 再运行 Kafka 消费者消费数据到 Hive
3. 运行 UserProfileETL 生成用户标签
4. 运行 UserConsumePredict 训练模型
5. 启动 Spring Boot 应用
6. 启动 XXL-Job 配置调度

---

## 其他常见问题

### 问题：HDFS 权限错误
```
Permission denied: user=xxx, access=WRITE, inode="/user/xxx"
```

**解决方案**：
```bash
# 创建目录并设置权限
hdfs dfs -mkdir -p /user/hive/warehouse
hdfs dfs -chmod -R 755 /user/hive/warehouse
hdfs dfs -chown -R hadoop:hadoop /user/hive/warehouse
```

### 问题：Redis 连接失败
```
Unable to connect to Redis
```

**解决方案**：
1. 检查 Redis 是否启动：`redis-cli ping`
2. 检查密码配置：`config/get requirepass`
3. 检查 application.yml 中的 Redis 配置

---

## 快速检查清单

- [ ] MySQL 数据库 `userprofile` 是否存在
- [ ] MySQL 表 `user_tag` 和 `user_consume_predict` 是否存在
- [ ] Hive Metastore 数据库是否正常（MySQL 或 Derby）
- [ ] HDFS 目录 `/user/hive/warehouse` 是否存在且有权限
- [ ] Kafka 是否正常运行
- [ ] Redis 是否正常运行
- [ ] Spark 可以正常连接 Hive

---

## 获取帮助

如果以上解决方案都无法解决问题，请：

1. 查看相关组件的日志文件
2. 检查各组件的配置文件是否正确
3. 确认所有服务都已正常启动
4. 查看部署文档中的常见问题部分
