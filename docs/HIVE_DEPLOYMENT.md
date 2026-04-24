# Hive 1.1.1 部署指南

## 环境说明
- 操作系统：CentOS 7.9
- 运行用户：hadoop
- 安装目录：/opt/bigdata/services/hive
- 元数据存储：MySQL 5.7

---

## 前置依赖

- ✅ JDK 8 已安装并配置
- ✅ Hadoop 2.6.5 已安装并启动
- ✅ MySQL 5.7 已安装并配置
- ✅ Hive 元数据库已创建

---

## 部署步骤

### 步骤1：解压 Hive

```bash
cd /opt/bigdata/software

tar -zxvf apache-hive-1.1.1-bin.tar.gz -C /opt/bigdata/services/

cd /opt/bigdata/services
mv apache-hive-1.1.1-bin hive
```

### 步骤2：配置环境变量

```bash
vim ~/.bashrc
```

添加：

```bash
# Hive
export HIVE_HOME=/opt/bigdata/services/hive
export PATH=$PATH:$HIVE_HOME/bin
```

生效：

```bash
source ~/.bashrc
```

### 步骤3：复制并修改配置文件

#### 3.1 hive-env.sh

```bash
cd $HIVE_HOME/conf

cp hive-env.sh.template hive-env.sh
vim hive-env.sh
```

添加：

```bash
export HADOOP_HOME=/opt/bigdata/services/hadoop
export HIVE_CONF_DIR=/opt/bigdata/services/hive/conf
export HIVE_AUX_JARS_PATH=$HIVE_HOME/lib
```

#### 3.2 hive-site.xml

```bash
vim hive-site.xml
```

**关键：需要修改以下配置项**

| 配置项 | 值 |
|--------|-----|
| javax.jdo.option.ConnectionURL | `jdbc:mysql://localhost:3306/hive?createDatabaseIfNotExist=true&useSSL=false&characterEncoding=utf8` |
| javax.jdo.option.ConnectionDriverName | `com.mysql.jdbc.Driver` |
| javax.jdo.option.ConnectionUserName | `hive` 或 `root` |
| javax.jdo.option.ConnectionPassword | `hive123` 或 `root123` |
| hive.metastore.schema.verification | `false` |
| hive.metastore.warehouse.dir | `/user/hive/warehouse` |
| hive.exec.scratchdir | `/tmp/hive` |

**完整 hive-site.xml 示例**：

```xml
<?xml version="1.0" encoding="UTF-8" standalone="no"?>
<?xml-stylesheet type="text/xsl" href="configuration.xsl"?>
<configuration>
    <!-- 元数据存储配置 - MySQL -->
    <property>
        <name>javax.jdo.option.ConnectionURL</name>
        <value>jdbc:mysql://localhost:3306/hive?createDatabaseIfNotExist=true&useSSL=false&characterEncoding=utf8</value>
    </property>
    <property>
        <name>javax.jdo.option.ConnectionDriverName</name>
        <value>com.mysql.jdbc.Driver</value>
    </property>
    <property>
        <name>javax.jdo.option.ConnectionUserName</name>
        <value>root</value>
    </property>
    <property>
        <name>javax.jdo.option.ConnectionPassword</name>
        <value>root123</value>
    </property>

    <!-- HDFS存储配置 -->
    <property>
        <name>hive.metastore.warehouse.dir</name>
        <value>/user/hive/warehouse</value>
    </property>
    <property>
        <name>hive.exec.scratchdir</name>
        <value>/tmp/hive</value>
    </property>

    <!-- 元数据验证配置 -->
    <property>
        <name>hive.metastore.schema.verification</name>
        <value>false</value>
    </property>

    <!-- 查询显示配置 -->
    <property>
        <name>hive.cli.print.header</name>
        <value>true</value>
    </property>
    <property>
        <name>hive.cli.print.current.db</name>
        <value>true</value>
    </property>

    <!-- 解决系统变量未解析问题 - 显式配置临时目录 -->
    <property>
        <name>hive.exec.local.scratchdir</name>
        <value>/opt/bigdata/services/hive/tmp/${user.name}</value>
    </property>
    <property>
        <name>hive.downloaded.resources.dir</name>
        <value>/opt/bigdata/services/hive/tmp/${hive.session.id}_resources</value>
    </property>
    <property>
        <name>hive.server2.logging.operation.log.location</name>
        <value>/opt/bigdata/services/hive/tmp/operation_logs</value>
    </property>
</configuration>
```

> **💡 建议**：连接 MySQL 元数据时直接用 root 用户，避免 hive 用户的权限问题（见下文踩坑点）。

### 步骤4：下载 MySQL JDBC 驱动

```bash
cd /opt/bigdata/software

# 下载 MySQL JDBC 驱动（5.x 版本，兼容 MySQL 5.7）
wget https://repo1.maven.org/maven2/mysql/mysql-connector-java/5.1.49/mysql-connector-java-5.1.49.jar

# 复制到 Hive 的 lib 目录
cp mysql-connector-java-5.1.49.jar /opt/bigdata/services/hive/lib/

# 验证
ls -la /opt/bigdata/services/hive/lib/ | grep mysql
```

### 步骤5：在 HDFS 上创建 Hive 目录并设置权限

```bash
# 创建 HDFS 目录
hdfs dfs -mkdir -p /tmp
hdfs dfs -mkdir -p /user/hive/warehouse

# 设置写权限（重要，否则 Hive 无法写入）
hdfs dfs -chmod g+w /tmp
hdfs dfs -chmod g+w /user/hive/warehouse

# 验证
hdfs dfs -ls /
hdfs dfs -ls /user/hive/
```

### 步骤6：初始化 Hive 元数据库

```bash
schematool -dbType mysql -initSchema
```

**成功标志**：

```
Starting metastore schema initialization to 1.1.0
Initialization script hive-schema-1.1.0.mysql.sql
Initialization script completed
schemaTool completed
```

### 步骤7：创建本地临时目录

```bash
mkdir -p /opt/bigdata/services/hive/tmp
```

### 步骤8：验证 Hive 安装

```bash
# 启动 Hive CLI
hive
```

在 Hive 命令行中执行：

```sql
-- 查看所有数据库
show databases;

-- 创建测试数据库
create database test_db;

-- 使用数据库
use test_db;

-- 创建测试表
create table student(id int, name string);

-- 插入数据
insert into student values(1, '张三'), (2, '李四');

-- 查询数据
select * from student;

-- 退出
exit;
```

---

## ⚠️ Hive 部署踩坑点

### 坑点 1：MySQL 连接错误 - Access denied for user 'hive'@'localhost'

**错误信息**：

```
org.apache.hadoop.hive.metastore.HiveMetaException: Failed to get schema version.
Caused by: java.sql.SQLException: Access denied for user 'hive'@'localhost' (using password: YES)
```

**原因**：MySQL 中 `localhost` 是特殊处理的！
- 只创建了 `'hive'@'%'` 用户（允许任意主机访问）
- 但 `localhost` 会优先匹配 `'hive'@'localhost'`，而这个用户不存在

**解决方案**：

```sql
-- 用 root 登录 MySQL
mysql -uroot -proot123

-- 执行以下 SQL
CREATE USER 'hive'@'localhost' IDENTIFIED BY 'hive123';
GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'localhost';
FLUSH PRIVILEGES;
```

**或者更简单**：直接在 `hive-site.xml` 中用 root 用户连接（开发环境推荐）

```xml
<property>
    <name>javax.jdo.option.ConnectionUserName</name>
    <value>root</value>
</property>
<property>
    <name>javax.jdo.option.ConnectionPassword</name>
    <value>root123</value>
</property>
```

---

### 坑点 2：jline 版本冲突 - Found class jline.Terminal, but interface was expected

**错误信息**：

```
java.lang.IncompatibleClassChangeError: Found class jline.Terminal, but interface was expected
```

**原因**：Hadoop 和 Hive 的 jline 库版本冲突
- Hadoop 2.6.5 自带的是 `jline-0.9.94.jar`（旧版，class）
- Hive 1.1.1 需要的是 `jline-2.12.jar`（新版，interface）
- Hive 运行时先加载了 Hadoop 的旧版 jline，就报错了

**解决方案**：

```bash
# 1. 先找到 Hive 的 jline jar 包
ls $HIVE_HOME/lib/jline-*.jar
# 应该看到：jline-2.12.jar

# 2. 备份 Hadoop 原来的旧版 jline
mv $HADOOP_HOME/share/hadoop/yarn/lib/jline-0.9.94.jar $HADOOP_HOME/share/hadoop/yarn/lib/jline-0.9.94.jar.bak

# 3. 把 Hive 的新版 jline 复制到 Hadoop
cp $HIVE_HOME/lib/jline-2.12.jar $HADOOP_HOME/share/hadoop/yarn/lib/

# 验证
ls $HADOOP_HOME/share/hadoop/yarn/lib/jline-*.jar
# 应该看到：jline-2.12.jar
```

**然后重新执行初始化或启动 Hive**。

---

### 坑点 3：系统变量未解析 - Relative path in absolute URI

**错误信息**：

```
Exception in thread "main" java.lang.RuntimeException: java.lang.IllegalArgumentException: java.net.URISyntaxException: Relative path in absolute URI: ${system:java.io.tmpdir%7D/$%7Bsystem:user.name%7D
```

**原因**：Hive 配置文件中的系统变量（如 `${system:java.io.tmpdir}`）没有被正确解析，Hive 试图把变量名当作实际路径来创建 URI，当然会失败。

> **SLF4J 警告可以忽略**，那只是日志包冲突，不影响功能。

**解决方案**：在 `hive-site.xml` 中显式配置临时目录

```xml
<!-- 解决系统变量未解析问题 - 显式配置临时目录 -->
<property>
    <name>hive.exec.local.scratchdir</name>
    <value>/opt/bigdata/services/hive/tmp/${user.name}</value>
</property>
<property>
    <name>hive.downloaded.resources.dir</name>
    <value>/opt/bigdata/services/hive/tmp/${hive.session.id}_resources</value>
</property>
<property>
    <name>hive.server2.logging.operation.log.location</name>
    <value>/opt/bigdata/services/hive/tmp/operation_logs</value>
</property>
```

然后创建本地临时目录：

```bash
mkdir -p /opt/bigdata/services/hive/tmp
```

---

## 💡 经验总结

1. **Hive 1.x 坑多**：Hive 1.x 版本有很多已知的兼容性问题，部署时大概率会遇到 jline 冲突、变量未解析等问题
2. **MySQL 用户注意**：不要只创建 `'hive'@'%'`，一定要同时创建 `'hive'@'localhost'`，或者直接用 root 用户更省事
3. **jline 冲突是必然**：Hadoop 2.x + Hive 1.x 的组合 100% 会遇到 jline 版本冲突，这是最常见的坑
4. **系统变量解析问题普遍**：`${system:java.io.tmpdir}` 无法解析也是 Hive 1.x 的经典问题，显式配置路径是最可靠的解决方案
5. **SLF4J 警告不用管**：看到 multiple SLF4J bindings 直接忽略，不影响任何功能

---

## ✅ 检查清单

- [ ] Hive 压缩包已解压到 `/opt/bigdata/services/hive`
- [ ] 环境变量已配置到 `~/.bashrc`
- [ ] `hive-env.sh` 已配置 HADOOP_HOME
- [ ] `hive-site.xml` 已正确配置 MySQL 连接信息
- [ ] 已添加 3 个本地临时目录配置（解决变量未解析问题）
- [ ] MySQL JDBC 驱动已复制到 `$HIVE_HOME/lib/`
- [ ] HDFS 目录 `/tmp` 和 `/user/hive/warehouse` 已创建，权限正确
- [ ] jline 包已替换（新版 jline-2.12.jar 已复制到 Hadoop）
- [ ] `schematool -dbType mysql -initSchema` 初始化成功
- [ ] 本地临时目录 `/opt/bigdata/services/hive/tmp` 已创建
- [ ] `hive` 命令能正常进入 CLI
- [ ] 能创建数据库、表、执行查询
