# Redis 6.2.14 部署指南

## 环境说明
- 操作系统：CentOS 7.9
- 运行用户：hadoop
- 安装目录：/opt/bigdata/services/redis
- 数据目录：/opt/bigdata/data/redis
- 日志目录：/opt/bigdata/logs/redis

---

## 部署步骤

### 步骤1：安装编译依赖

```bash
# 在 nvwang 用户下执行
sudo yum install -y gcc gcc-c++ make tcl

# 验证 gcc 版本（CentOS7 自带 4.8.5，虽然版本低，但足够编译 Redis 6.x）
gcc --version
# 应该显示 gcc (GCC) 4.8.5
```

### 步骤2：创建必要目录

```bash
# 在 hadoop 用户下执行
mkdir -p /opt/bigdata/services/redis
mkdir -p /opt/bigdata/data/redis
mkdir -p /opt/bigdata/logs/redis
```

### 步骤3：编译安装

```bash
# 在 hadoop 用户下执行
cd /opt/bigdata/software

# 解压
tar -zxvf redis-6.2.14.tar.gz
cd redis-6.2.14

# 编译（使用多核加速，CentOS7 自带 gcc 4.8.5 可以成功编译）
make MALLOC=libc -j4

# 安装到指定目录
make PREFIX=/opt/bigdata/services/redis install
```

### 步骤4：配置 redis.conf

```bash
# 复制配置文件
cp /opt/bigdata/software/redis-6.2.14/redis.conf /opt/bigdata/services/redis/

# 编辑配置
vim /opt/bigdata/services/redis/redis.conf
```

**需要修改的配置项**：

```ini
# 绑定地址（允许所有 IP 访问）
bind 0.0.0.0

# 端口
port 6379

# 保护模式关闭（配合密码使用）
protected-mode no

# 后台运行
daemonize yes

# pid 文件路径
pidfile /opt/bigdata/services/redis/redis.pid

# 日志文件路径
logfile "/opt/bigdata/logs/redis/redis.log"

# 数据目录
dir /opt/bigdata/data/redis

# 设置密码（必须）
requirepass redis123

# AOF 持久化开启
appendonly yes

# 内存配置
maxmemory 512mb
maxmemory-policy allkeys-lru
```

### 步骤5：配置环境变量

```bash
vim ~/.bashrc
```

添加：

```bash
# Redis
export REDIS_HOME=/opt/bigdata/services/redis
export PATH=$PATH:$REDIS_HOME/bin
```

生效：

```bash
source ~/.bashrc
```

### 步骤6：启动和验证

```bash
# 启动 Redis
redis-server /opt/bigdata/services/redis/redis.conf

# 验证进程
ps -ef | grep redis

# 验证端口
netstat -tlnp | grep 6379

# 测试连接
redis-cli -a redis123 ping
# 返回 PONG 表示成功
```

---

## ⚠️ Redis 常见问题

### 问题 1：编译失败

```bash
# 清理后重新编译
make distclean
make MALLOC=libc -j4
```

### 问题 2：启动失败，权限问题

```bash
# 确保目录权限正确
sudo chown -R hadoop:hadoop /opt/bigdata/services/redis
sudo chown -R hadoop:hadoop /opt/bigdata/data/redis
sudo chown -R hadoop:hadoop /opt/bigdata/logs/redis
```

---

## ✅ 检查清单

- [ ] gcc gcc-c++ make 已安装
- [ ] services、data、logs 目录已创建
- [ ] Redis 编译成功
- [ ] Redis 安装到指定目录
- [ ] redis.conf 已正确配置（bind、daemonize、logfile、dir、requirepass 等）
- [ ] 环境变量已配置到 `~/.bashrc`
- [ ] Redis 服务启动成功
- [ ] `redis-cli -a redis123 ping` 返回 PONG
