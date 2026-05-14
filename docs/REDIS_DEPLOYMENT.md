# Redis 6.2.14 部署指南

## 环境说明

- 操作系统：CentOS 7.9
- 运行用户：hadoop
- Redis 版本：6.2.14
- 安装目录：`/opt/bigdata/services/redis`
- 数据目录：`/opt/bigdata/data/redis`
- 日志目录：`/opt/bigdata/logs/redis`

---

## 前置准备

### 安装编译依赖（需要 sudo 权限）

```bash
# 使用 nvwang 用户执行
sudo yum install -y gcc gcc-c++ make tcl

# 验证 gcc 版本（CentOS 7 自带的 4.8.5 即可编译成功）
gcc --version
# 应该显示 gcc (GCC) 4.8.5

# 验证其他编译工具
make --version | head -1
ldd --version | head -1

# 如果缺少 libatomic
sudo yum install -y libatomic
```

### 创建必要目录

```bash
su - hadoop
mkdir -p /opt/bigdata/services/redis
mkdir -p /opt/bigdata/data/redis
mkdir -p /opt/bigdata/logs/redis
```

---

## 编译安装 Redis

### 解压源码

```bash
cd /opt/bigdata/software
tar -zxvf redis-6.2.14.tar.gz
cd redis-6.2.14
```

### 编译

```bash
# 使用 MALLOC=libc 编译（CentOS 7 默认 glibc，不用 jemalloc）
make MALLOC=libc -j4

# 编译测试（可选，耗时较长）
# make test
```

> **踩坑点**：CentOS 7 的 gcc 4.8.5 可以编译 Redis 6.2.14，但如果编译失败，尝试：
> ```bash
> make distclean
> make MALLOC=libc -j4
> # 或降低优化级别
> make CFLAGS="-O1" MALLOC=libc -j4
> ```

### 安装到指定目录

```bash
make PREFIX=/opt/bigdata/services/redis install
```

验证安装结果：

```bash
ls -la /opt/bigdata/services/redis/bin/
# 应该看到：redis-server, redis-cli, redis-benchmark, redis-check-aof, redis-check-rdb, redis-sentinel
```

---

## 配置 Redis

### 复制配置文件

```bash
cd /opt/bigdata/software/redis-6.2.14
cp redis.conf /opt/bigdata/services/redis/
```

### 修改配置文件

```bash
vim /opt/bigdata/services/redis/redis.conf
```

修改以下核心配置项：

```ini
bind 0.0.0.0                    # 允许所有 IP 访问（开发环境）
port 6379                        # 监听端口
protected-mode no                # 关闭保护模式（配合密码使用）
daemonize yes                    # 后台守护进程运行
pidfile /opt/bigdata/services/redis/redis.pid
logfile "/opt/bigdata/logs/redis/redis.log"
dir /opt/bigdata/data/redis      # 数据持久化目录
requirepass redis123             # 密码

# AOF 持久化
appendonly yes
appendfilename "appendonly.aof"
appendfsync everysec

# RDB 持久化
save 900 1
save 300 10
save 60 10000
dbfilename dump.rdb

# 内存管理
maxmemory 512mb                  # 根据虚拟机内存调整
maxmemory-policy allkeys-lru     # LRU 淘汰策略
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

---

## 配置环境变量

```bash
vim ~/.bashrc
```

添加：

```bash
# Redis
export REDIS_HOME=/opt/bigdata/services/redis
export PATH=$PATH:$REDIS_HOME/bin
```

生效并验证：

```bash
source ~/.bashrc
redis-cli --version
# 应该输出：redis-cli 6.2.14
```

---

## 启动与验证

### 启动 Redis

```bash
redis-server /opt/bigdata/services/redis/redis.conf
```

### 验证

```bash
# 检查进程
ps -ef | grep redis

# 检查端口
netstat -tlnp | grep 6379
# 应该看到 0.0.0.0:6379 处于 LISTEN 状态

# 查看日志
tail -f /opt/bigdata/logs/redis/redis.log
```

### 连接测试

```bash
# 方式 1：直接带密码连接
redis-cli -a redis123

# 方式 2：先连接再认证
redis-cli
auth redis123
```

进入 Redis CLI 后测试：

```bash
ping              # 返回 PONG
set name "UserProfile"
get name          # 返回 "UserProfile"
keys *
exit
```

---

## 停止与重启

```bash
# 安全停止（推荐）
redis-cli -a redis123 shutdown

# 重启
redis-server /opt/bigdata/services/redis/redis.conf

# 验证
redis-cli -a redis123 ping
```

---

## 配置开机启动（可选）

```bash
sudo vim /etc/systemd/system/redis.service
```

内容：

```ini
[Unit]
Description=Redis 6.2.14
After=network.target

[Service]
Type=forking
User=hadoop
Group=hadoop
PIDFile=/opt/bigdata/services/redis/redis.pid
ExecStart=/opt/bigdata/services/redis/bin/redis-server /opt/bigdata/services/redis/redis.conf
ExecReload=/bin/kill -s HUP $MAINPID
ExecStop=/bin/kill -s QUIT $MAINPID
PrivateTmp=true

[Install]
WantedBy=multi-user.target
```

启用：

```bash
sudo systemctl daemon-reload
sudo systemctl enable redis
sudo systemctl start redis
```

---

## 常见问题

### 编译失败

```bash
make distclean
make MALLOC=libc -j4
# 如果仍有问题
make CFLAGS="-O1" MALLOC=libc -j4
```

### 启动失败 — 权限问题

```bash
sudo chown -R hadoop:hadoop /opt/bigdata/services/redis
sudo chown -R hadoop:hadoop /opt/bigdata/data/redis
sudo chown -R hadoop:hadoop /opt/bigdata/logs/redis
```

### 密码认证失败

```bash
# 确认配置文件中的密码
grep requirepass /opt/bigdata/services/redis/redis.conf
# 重启 Redis 生效
redis-cli -a redis123 shutdown
redis-server /opt/bigdata/services/redis/redis.conf
```

### 绑定 0.0.0.0 后外部仍无法访问

```bash
# 关闭防火墙（开发环境）
sudo systemctl stop firewalld
sudo systemctl disable firewalld

# 或只放行 6379 端口
sudo firewall-cmd --zone=public --add-port=6379/tcp --permanent
sudo firewall-cmd --reload
```

### 内存不足

```bash
# 修改 maxmemory
vim /opt/bigdata/services/redis/redis.conf
# 减小值，如 maxmemory 256mb
redis-cli -a redis123 shutdown
redis-server /opt/bigdata/services/redis/redis.conf
```

---

## 常用 Redis 命令

### 键值操作

```bash
set key value          # 设置值
get key                # 获取值
exists key             # 检查键是否存在
expire key 60          # 设置过期时间（秒）
ttl key                # 查看剩余过期时间
del key                # 删除键
keys *                 # 查看所有键
flushall               # 清空所有数据（慎用！）
```

### Hash 操作（用户画像常用）

```bash
hset user:1001 name "张三" age 25 city "北京"   # 设置字段
hgetall user:1001                                 # 获取所有字段
hget user:1001 name                               # 获取指定字段
hmget user:1001 name age city                     # 获取多个字段
hdel user:1001 city                               # 删除字段
hkeys user:1001                                   # 查看所有字段名
hvals user:1001                                   # 查看所有字段值
```

### 服务管理

```bash
info              # 服务器信息
info memory       # 内存使用情况
config get *      # 查看所有配置
monitor           # 实时打印日志
```

---

## 项目集成说明

本项目中 Redis 主要用于：

1. **用户标签缓存** — 缓存高频访问的用户画像标签，减少 MySQL 查询压力
2. **热点用户数据** — 存储活跃用户的全量画像数据
3. **实时计算中间结果** — Spark Streaming 等实时计算的临时结果存储

**Spring Boot 集成配置**：

```yaml
spring:
  redis:
    host: localhost
    port: 6379
    password: redis123
    database: 0
    timeout: 3000ms
    lettuce:
      pool:
        max-active: 8
        max-wait: -1ms
        max-idle: 8
        min-idle: 0
```

---

## 部署检查清单

- [ ] Redis 编译成功
- [ ] make install 安装到 `/opt/bigdata/services/redis`
- [ ] 数据目录和日志目录已创建
- [ ] `redis.conf` 已正确配置（bind、daemonize、密码、AOF、maxmemory）
- [ ] 环境变量已配置并生效
- [ ] Redis 服务已启动
- [ ] `redis-cli -a redis123 ping` 返回 PONG

---

> 最后更新：2026-05-14 | 环境：CentOS 7.9, Redis 6.2.14, hadoop 用户
