# MySQL 5.7 部署指南

## 环境说明
- 操作系统：CentOS 7.9
- 运行用户：hadoop（运行时）、nvwang（sudo操作）
- 安装目录：/opt/bigdata/services/mysql
- 数据目录：/opt/bigdata/data/mysql
- 日志目录：/opt/bigdata/logs/mysql

---

## 部署步骤

### 步骤1：卸载系统自带 mariadb（必须！）

```bash
# 在 nvwang 用户下执行
sudo yum remove -y mariadb-libs
```

### 步骤2：解压 MySQL

```bash
# 在 hadoop 用户下执行
cd /opt/bigdata/software

tar -zxvf mysql-5.7.33-linux-glibc2.12-x86_64.tar.gz -C /opt/bigdata/services/

cd /opt/bigdata/services
mv mysql-5.7.33-linux-glibc2.12-x86_64 mysql
```

### 步骤3：创建 mysql 用户和目录

```bash
# 在 nvwang 用户下执行

# 创建 mysql 用户（不登录，不创建家目录）
sudo useradd -M -s /sbin/nologin mysql

# 创建数据和日志目录
sudo mkdir -p /opt/bigdata/data/mysql
sudo mkdir -p /opt/bigdata/logs/mysql

# ⚠️ 关键点：修改所有者为 mysql:mysql
sudo chown -R mysql:mysql /opt/bigdata/services/mysql
sudo chown -R mysql:mysql /opt/bigdata/data/mysql
sudo chown -R mysql:mysql /opt/bigdata/logs/mysql
```

### 步骤4：配置 my.cnf

```bash
# 在 nvwang 用户下执行
sudo vim /etc/my.cnf
```

完整内容：

```ini
[mysqld]
basedir=/opt/bigdata/services/mysql
datadir=/opt/bigdata/data/mysql
port=3306
socket=/tmp/mysql.sock
character-set-server=utf8mb4
default-storage-engine=INNODB
max_connections=200

# 日志配置
log-error=/opt/bigdata/logs/mysql/mysql-error.log

[mysql]
socket=/tmp/mysql.sock
default-character-set=utf8mb4

[client]
socket=/tmp/mysql.sock
default-character-set=utf8mb4
```

> **⚠️ 重要**：配置了 `log-error` 后，MySQL 初始化的所有输出都会写到日志文件里，不会显示在屏幕上！

---

## ⚠️ 初始化数据库超级踩坑点

### ❌ 错误方式（会失败）

```bash
# 在 hadoop 用户下执行，大概率会权限报错
cd /opt/bigdata/services/mysql
./bin/mysqld --initialize --user=mysql --basedir=/opt/bigdata/services/mysql --datadir=/opt/bigdata/data/mysql
```

**错误信息**：

```
mysqld: Can't create/write to file '/opt/bigdata/data/mysql/is_writable' (Errcode: 13 - Permission denied)
--initialize specified but the data directory exists and is not writable. Aborting.
```

---

### 🔍 失败原因分析

1. **原因 1：SELinux**（CentOS 7 默认开启 Enforcing 模式）

   ```bash
   getenforce
   # 输出 Enforcing 表示开启，会阻止 MySQL 写入非标准目录
   ```

2. **原因 2：上级目录权限**
   - `/opt/bigdata/` 所有者是 `hadoop:hadoop`
   - MySQL 进程以 `mysql` 用户运行
   - 虽然 mysql 目录权限正确，但 SELinux 的安全策略会阻止

3. **原因 3：临时密码找不到**
   - 配置了 `log-error` 后，所有输出都写到日志里了
   - 屏幕上不会显示临时密码！

---

### ✅ 正确方式 1：用 root 身份初始化（推荐，100% 成功）

```bash
# 在 nvwang 用户下执行
sudo su -

# 确保数据目录为空
rm -rf /opt/bigdata/data/mysql/*

# 确保所有者正确
chown -R mysql:mysql /opt/bigdata/data/mysql
chown -R mysql:mysql /opt/bigdata/logs/mysql

# 用 root 身份执行初始化
cd /opt/bigdata/services/mysql
./bin/mysqld --initialize --user=mysql --basedir=/opt/bigdata/services/mysql --datadir=/opt/bigdata/data/mysql

# 退出 root
exit
```

### ✅ 正确方式 2：先关闭 SELinux 再初始化

```bash
# 在 nvwang 用户下执行
sudo setenforce 0  # 临时关闭
getenforce         # 验证，应该显示 Permissive

# 然后用 hadoop 用户初始化
su - hadoop
cd /opt/bigdata/services/mysql
./bin/mysqld --initialize --user=mysql --basedir=/opt/bigdata/services/mysql --datadir=/opt/bigdata/data/mysql
```

> **建议永久关闭 SELinux（开发环境）**：
>
> ```bash
> sudo vim /etc/selinux/config
> # 修改：SELINUX=disabled
> # 保存退出，重启生效
> ```

---

### 🔍 如何找到临时密码？

因为配置了 `log-error`，**临时密码不会显示在屏幕上**，要去日志文件里找：

```bash
# 在 nvwang 用户下执行
sudo cat /opt/bigdata/logs/mysql/mysql-error.log | grep "A temporary password"
```

**输出示例**：

```
2026-04-23T13:42:xx.xxxxxxZ 1 [Note] A temporary password is generated for root@localhost: abcdefghijk
```

> **⚠️ 注意**：密码后面可能有空格，复制时不要把空格也包含进去了！

---

### 🔧 如果找不到 / 忘记临时密码：重置 root 密码

```bash
# 在 nvwang 用户下执行

# 1. 停止 MySQL
sudo service mysql stop

# 2. 跳过授权表启动
sudo su -
cd /opt/bigdata/services/mysql
./bin/mysqld_safe --skip-grant-tables --user=mysql &
# 按 Ctrl+C 回到命令行

# 3. 新开一个终端，无密码登录
/opt/bigdata/services/mysql/bin/mysql -uroot
```

在 MySQL 命令行中执行：

```sql
-- 必须先刷新权限
FLUSH PRIVILEGES;

-- 修改 root 本地密码
ALTER USER 'root'@'localhost' IDENTIFIED BY 'root123';

-- 创建允许远程登录的 root 用户
CREATE USER 'root'@'%' IDENTIFIED BY 'root123';
GRANT ALL PRIVILEGES ON *.* TO 'root'@'%' WITH GRANT OPTION;
FLUSH PRIVILEGES;

-- 退出
exit;
```

回到 nvwang 终端：

```bash
# 杀死 MySQL 进程
sudo killall mysqld

# 正常启动
sudo service mysql start
```

---

### 步骤5：配置 MySQL 服务脚本

```bash
# 在 nvwang 用户下执行
sudo cp /opt/bigdata/services/mysql/support-files/mysql.server /etc/init.d/mysql
sudo chmod +x /etc/init.d/mysql

# 启动 MySQL
sudo service mysql start

# 验证状态
sudo service mysql status
```

### 步骤6：配置环境变量

```bash
# 在 hadoop 用户下执行
vim ~/.bashrc
```

添加：

```bash
# MySQL
export MYSQL_HOME=/opt/bigdata/services/mysql
export PATH=$PATH:$MYSQL_HOME/bin
```

生效：

```bash
source ~/.bashrc
```

验证：

```bash
mysql -uroot -proot123
# 能登录就成功了
```

### 步骤7：创建 Hive 元数据库（提前准备）

登录 MySQL 后执行：

```sql
CREATE DATABASE hive DEFAULT CHARSET utf8mb4;

-- 注意：需要同时创建 hive@% 和 hive@localhost
CREATE USER 'hive'@'%' IDENTIFIED BY 'hive123';
GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'%';

CREATE USER 'hive'@'localhost' IDENTIFIED BY 'hive123';
GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'localhost';

FLUSH PRIVILEGES;

SHOW DATABASES;
```

> **⚠️ 重要**：MySQL 中 `localhost` 是特殊处理的，必须单独创建 `'hive'@'localhost'` 用户，否则 Hive 连接会报 "Access denied" 错误！

---

## ✅ 检查清单

- [ ] 已卸载系统自带 mariadb-libs
- [ ] `/etc/my.cnf` 已正确配置，包含 log-error
- [ ] mysql 用户已创建
- [ ] 数据和日志目录已创建，所有者是 mysql:mysql
- [ ] SELinux 已关闭（Permissive 或 Disabled）
- [ ] 使用 root 身份初始化成功
- [ ] 已从日志中找到临时密码
- [ ] 服务脚本已复制到 /etc/init.d/mysql
- [ ] MySQL 服务启动成功
- [ ] 环境变量已配置
- [ ] root 密码已修改为 root123
- [ ] root@% 远程用户已创建
- [ ] hive 数据库已创建
- [ ] hive@% 和 hive@localhost 用户都已创建
- [ ] Windows 可以远程连接 3306 端口
