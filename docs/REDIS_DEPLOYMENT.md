# Redis 6.2.14 部署指南（已编译版）

## 环境说明
- 操作系统：CentOS 7.9
- 运行用户：hadoop
- 安装目录：/opt/bigdata/services/redis
- 数据目录：/opt/bigdata/data/redis
- 日志目录：/opt/bigdata/logs/redis
- Redis 版本：6.2.14
- 编译状态：✅ 已完成编译

---

## 前置依赖环境

- ✅ gcc gcc-c++ make 已安装（编译时已完成）
- ✅ Redis 源码已编译成功（在 /opt/bigdata/software/redis-6.2.14/src/）

---

## 部署步骤

### 步骤1：验证编译结果

```bash
# 检查编译后的可执行文件
ls -la /opt/bigdata/software/redis-6.2.14/src/redis-server
ls -la /opt/bigdata/software/redis-6.2.14/src/redis-cli
```

如果文件存在且有可执行权限，说明编译成功！

### 步骤2：安装 Redis 到指定目录

```bash
cd /opt/bigdata/software/redis-6.2.14

# 安装到 /opt/bigdata/services/redis
make PREFIX=/opt/bigdata/services/redis install
```

验证安装结果：

```bash
ls -la /opt/bigdata/services/redis/bin/
```

应该看到以下可执行文件：
- redis-server - Redis 服务器
- redis-cli - Redis 命令行客户端
- redis-benchmark - 性能测试工具
- redis-check-aof - AOF 文件检查工具
- redis-check-rdb - RDB 文件检查工具
- redis-sentinel - 哨兵模式（集群用）

### 步骤3：创建必要目录

```bash
mkdir -p /opt/bigdata/services/redis
mkdir -p /opt/bigdata/data/redis
mkdir -p /opt/bigdata/logs/redis
```

### 步骤4：复制并修改配置文件

```bash
cd /opt/bigdata/software/redis-6.2.14

# 复制配置文件到服务目录
cp redis.conf /opt/bigdata/services/redis/

# 编辑配置文件
vim /opt/bigdata/services/redis/redis.conf
```

修改以下核心配置项：

```ini
# 绑定地址，允许所有IP访问（开发环境）
bind 0.0.0.0

# 监听端口
port 6379

# 关闭保护模式（配合密码认证使用）
protected-mode no

# 后台守护进程方式运行
daemonize yes

# pid 文件路径
pidfile /opt/bigdata/services/redis/redis.pid

# 日志文件路径
logfile "/opt/bigdata/logs/redis/redis.log"

# 数据持久化目录
dir /opt/bigdata/data/redis

# 设置密码（建议设置，增加安全性）
requirepass redis123

# AOF 持久化开启
appendonly yes

# AOF 文件名
appendfilename "appendonly.aof"

# AOF 刷盘策略（每秒一次，性能和安全性平衡）
appendfsync everysec

# 最大内存限制（根据虚拟机内存调整，单位 mb/GB）
maxmemory 512mb

# 内存淘汰策略（LRU 优先删除最少使用的 key）
maxmemory-policy allkeys-lru

# RDB 持久化策略（默认即可）
save 900 1
save 300 10
save 60 10000

# RDB 文件名
dbfilename dump.rdb
```

**快速修改命令（可选，直接复制粘贴执行）**：

```bash
cd /opt/bigdata/services/redis

sed -i 's/bind 127.0.0.1/bind 0.0.0.0/g' redis.conf
sed -i 's/protected-mode yes/protected-mode no/g' redis.conf
sed -i 's/daemonize no/daemonize yes/g' redis.conf
sed -i 's#pidfile /var/run/redis_6379.pid#pidfile /opt/bigdata/services/redis/redis.pid#g' redis.conf
sed -i 's#logfile ""#logfile "/opt/bigdata/logs/redis/redis.log"#g' redis.conf
sed -i 's#dir ./#dir /opt/bigdata/data/redis#g' redis.conf
sed -i 's/# requirepass foobared/requirepass redis123/g' redis.conf
sed -i 's/appendonly no/appendonly yes/g' redis.conf
echo 'maxmemory 512mb' >> redis.conf
echo 'maxmemory-policy allkeys-lru' >> redis.conf
```

验证配置修改结果：

```bash
grep -E '^bind|^port|^protected-mode|^daemonize|^pidfile|^logfile|^dir|^requirepass|^appendonly|^maxmemory' /opt/bigdata/services/redis/redis.conf
```

### 步骤5：配置环境变量

```bash
vim ~/.bashrc
```

添加以下内容：

```bash
# Redis
export REDIS_HOME=/opt/bigdata/services/redis
export PATH=$PATH:$REDIS_HOME/bin
```

生效配置：

```bash
source ~/.bashrc

# 验证
redis-cli --version
# 应该输出：redis-cli 6.2.14
```

### 步骤6：启动 Redis 服务

```bash
# 启动
redis-server /opt/bigdata/services/redis/redis.conf
```

### 步骤7：验证启动

#### 7.1 检查进程

```bash
ps -ef | grep redis
# 应该看到 redis-server 进程
```

#### 7.2 检查端口

```bash
netstat -tlnp | grep 6379
# 应该看到 0.0.0.0:6379 处于 LISTEN 状态
```

#### 7.3 查看日志

```bash
tail -f /opt/bigdata/logs/redis/redis.log
# 应该看到启动成功的日志信息
```

#### 7.4 连接测试

```bash
# 方式1：直接带密码连接
redis-cli -a redis123

# 方式2：先连接，再认证
redis-cli
# 然后在交互模式输入
auth redis123
```

进入 Redis CLI 后，执行测试命令：

```bash
# 1. 测试连通性
ping
# 返回 PONG 表示成功

# 2. 设置键值
set name "UserProfile"
set project "BigData"
set version 1.0

# 3. 获取值
get name
get project
get version

# 4. 查看所有 keys
keys *

# 5. 退出
exit
```

---

## ⚠️ Redis 部署常见问题

### 问题1：启动失败 - Permission denied（权限问题）

**原因**：数据或日志目录没有写权限

**解决方案**：

```bash
# 修复目录权限
sudo chown -R hadoop:hadoop /opt/bigdata/services/redis
sudo chown -R hadoop:hadoop /opt/bigdata/data/redis
sudo chown -R hadoop:hadoop /opt/bigdata/logs/redis

# 然后重新启动
redis-server /opt/bigdata/services/redis/redis.conf
```

### 问题2：密码认证失败

```bash
# 1. 确认配置文件中的密码设置正确
grep requirepass /opt/bigdata/services/redis/redis.conf

# 2. 重启 Redis 生效
redis-cli -a redis123 shutdown
redis-server /opt/bigdata/services/redis/redis.conf
```

### 问题3：绑定 0.0.0.0 后外部还是无法访问

**原因**：防火墙未放行 6379 端口

**解决方案**：

```bash
# 关闭防火墙（开发环境）
sudo systemctl stop firewalld
sudo systemctl disable firewalld

# 或者只放行 6379 端口
sudo firewall-cmd --zone=public --add-port=6379/tcp --permanent
sudo firewall-cmd --reload
```

### 问题4：需要修改内存限制

```bash
vim /opt/bigdata/services/redis/redis.conf

# 修改 maxmemory 配置
maxmemory 256mb  # 根据虚拟机内存调整

# 重启生效
redis-cli -a redis123 shutdown
redis-server /opt/bigdata/services/redis/redis.conf
```

---

## 🛑 停止 Redis

```bash
# 方式1：用密码安全关闭
redis-cli -a redis123 shutdown

# 方式2：直接 kill 进程（不推荐，可能丢数据）
ps -ef | grep redis
kill -9 <redis_pid>
```

---

## 🔄 Redis 重启流程

```bash
# 1. 先停止
redis-cli -a redis123 shutdown

# 2. 等待 2 秒
sleep 2

# 3. 重新启动
redis-server /opt/bigdata/services/redis/redis.conf

# 4. 验证
redis-cli -a redis123 ping
# 返回 PONG 表示成功
```

---

## 💡 常用 Redis 命令

### 键值操作

```bash
# 设置值
set key value

# 获取值
get key

# 检查键是否存在
exists key

# 设置过期时间（秒）
expire key 60

# 查看剩余过期时间
ttl key

# 删除键
del key

# 查看所有键
keys *

# 清空所有数据（慎用！）
flushall
```

### Hash（哈希）类型操作（用户画像常用）

```bash
# 设置单个字段
hset user:1001 name "张三" age 25 city "北京"

# 获取所有字段和值
hgetall user:1001

# 获取指定字段
hget user:1001 name
hget user:1001 age

# 获取多个字段
hmget user:1001 name age city

# 删除字段
hdel user:1001 city

# 查看所有字段名
hkeys user:1001

# 查看所有字段值
hvals user:1001
```

### 其他常用命令

```bash
# 查看服务器信息
info

# 查看内存使用情况
info memory

# 查看所有配置
config get *

# 实时打印日志
monitor
```

---

## ✅ 部署检查清单

- [x] Redis 编译成功（已完成）
- [x] make install 安装到 /opt/bigdata/services/redis
- [x] bin 目录下所有可执行文件齐全
- [x] 数据目录 /opt/bigdata/data/redis 已创建
- [x] 日志目录 /opt/bigdata/logs/redis 已创建
- [x] redis.conf 已复制并正确配置
  - [x] bind 0.0.0.0
  - [x] daemonize yes
  - [x] pidfile 路径正确
  - [x] logfile 路径正确
  - [x] dir 数据目录正确
  - [x] requirepass redis123 已设置
  - [x] appendonly yes 已开启
  - [x] maxmemory 已设置
- [x] 环境变量已配置并生效
- [x] redis-cli --version 正常
- [x] Redis 服务已启动
- [x] 端口 6379 正常监听
- [x] redis-cli -a redis123 ping 返回 PONG
- [x] set/get 测试成功

---

## 📝 Redis 应用场景

本项目中 Redis 主要用于：

1. **用户标签缓存** - 缓存高频访问的用户画像标签，减少 MySQL 查询压力
2. **热点用户数据** - 存储活跃用户的全量画像数据
3. **实时计算中间结果** - Spark Streaming 等实时计算的临时结果存储
4. **分布式锁** - 任务调度（XXL-Job）或并发控制场景使用

---

> **最后更新**：2026-04-23
> **环境**：CentOS 7.9, Redis 6.2.14, hadoop 用户
