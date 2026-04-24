# Redis 6.2.14 编译部署指南

## 环境说明
- 操作系统：CentOS 7.9.2009
- 安装目录：/opt/bigdata/services/redis
- 数据目录：/opt/bigdata/data/redis
- 日志目录：/opt/bigdata/logs/redis
- 运行用户：hadoop
- Redis版本：6.2.14

---

## 一、前置准备

### 1.1 安装编译依赖（root权限）
```bash
# 使用nvwang用户执行
sudo yum install -y gcc gcc-c++ make tcl

# 验证gcc版本（CentOS7自带的4.8.5版本即可编译成功）
gcc --version
# 应该显示 gcc (GCC) 4.8.5
```

### 1.2 创建必要目录
```bash
# 切换到hadoop用户
su - hadoop

# 创建目录
mkdir -p /opt/bigdata/services/redis
mkdir -p /opt/bigdata/data/redis
mkdir -p /opt/bigdata/logs/redis
```

---

## 二、编译安装Redis

### 2.1 解压源码包
```bash
cd /opt/bigdata/software
tar -zxvf redis-6.2.14.tar.gz
cd redis-6.2.14
```

### 2.2 编译Redis
```bash
# 编译（使用多核加速，根据CPU核心数调整-j参数）
make MALLOC=libc -j4

# 编译测试（可选，耗时较长）
# make test

# 安装到指定目录
make PREFIX=/opt/bigdata/services/redis install
```

### 2.3 验证安装
```bash
# 查看安装结果
ls -la /opt/bigdata/services/redis/bin/

# 应该看到以下文件：
# redis-benchmark  redis-check-aof  redis-check-rdb  redis-cli  redis-sentinel  redis-server
```

---

## 三、配置Redis

### 3.1 复制配置文件
```bash
cd /opt/bigdata/software/redis-6.2.14
cp redis.conf /opt/bigdata/services/redis/
cp sentinel.conf /opt/bigdata/services/redis/  # 可选，哨兵模式用
```

### 3.2 修改配置文件
```bash
vim /opt/bigdata/services/redis/redis.conf
```

修改以下配置项（找到对应行进行修改）：

```ini
# 绑定地址，允许所有IP访问（生产环境需要限制）
bind 0.0.0.0

# 端口，默认6379
port 6379

# 保护模式关闭（需要配合密码使用）
protected-mode no

# 后台运行
daemonize yes

# pid文件路径
pidfile /opt/bigdata/services/redis/redis.pid

# 日志文件路径
logfile "/opt/bigdata/logs/redis/redis.log"

# 数据目录
dir /opt/bigdata/data/redis

# 设置密码（必须设置，否则不安全）
requirepass redis123

# 持久化配置 - RDB
save 900 1
save 300 10
save 60 10000

# RDB文件名
dbfilename dump.rdb

# AOF持久化开启
appendonly yes

# AOF文件名
appendfilename "appendonly.aof"

# AOF刷盘策略
appendfsync everysec

# 内存管理策略（当内存达到上限时）
maxmemory 512mb
maxmemory-policy allkeys-lru
```

**快速修改命令（可选）：**
```bash
sed -i 's/bind 127.0.0.1/bind 0.0.0.0/g' /opt/bigdata/services/redis/redis.conf
sed -i 's/protected-mode yes/protected-mode no/g' /opt/bigdata/services/redis/redis.conf
sed -i 's/daemonize no/daemonize yes/g' /opt/bigdata/services/redis/redis.conf
sed -i 's/pidfile \/var\/run\/redis_6379.pid/pidfile \/opt\/bigdata\/services\/redis\/redis.pid/g' /opt/bigdata/services/redis/redis.conf
sed -i 's/logfile ""/logfile "\/opt\/bigdata\/logs\/redis\/redis.log"/g' /opt/bigdata/services/redis/redis.conf
sed -i 's/dir .\//dir \/opt\/bigdata\/data\/redis/g' /opt/bigdata/services/redis/redis.conf
sed -i 's/# requirepass foobared/requirepass redis123/g' /opt/bigdata/services/redis/redis.conf
sed -i 's/appendonly no/appendonly yes/g' /opt/bigdata/services/redis/redis.conf
echo 'maxmemory 512mb' >> /opt/bigdata/services/redis/redis.conf
echo 'maxmemory-policy allkeys-lru' >> /opt/bigdata/services/redis/redis.conf
```

---

## 四、配置环境变量

```bash
vim ~/.bashrc
```

添加以下内容：

```bash
# Redis
export REDIS_HOME=/opt/bigdata/services/redis
export PATH=$PATH:$REDIS_HOME/bin
```

使配置生效：
```bash
source ~/.bashrc

# 验证
redis-cli --version
# 应该显示 redis-cli 6.2.14
```

---

## 五、启动Redis服务

### 5.1 启动服务
```bash
redis-server /opt/bigdata/services/redis/redis.conf
```

### 5.2 验证启动
```bash
# 检查进程
ps -ef | grep redis

# 或者使用jps（如果Java环境已配置）
jps

# 检查端口
netstat -tlnp | grep 6379

# 查看日志
tail -f /opt/bigdata/logs/redis/redis.log
```

### 5.3 连接测试
```bash
# 使用密码连接
redis-cli -a redis123

# 或者先连接再认证
redis-cli
auth redis123

# 测试命令
ping
# 返回 PONG

set testkey "Hello Redis"
get testkey
# 返回 "Hello Redis"

keys *
# 查看所有key
```

---

## 六、配置开机启动（可选）

### 6.1 创建启动脚本
```bash
# 使用root用户
sudo su -

# 创建服务文件
vim /etc/systemd/system/redis.service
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

### 6.2 启用开机启动
```bash
# 重新加载systemd
systemctl daemon-reload

# 设置开机启动
systemctl enable redis

# 启动/停止/状态查看
systemctl start redis
systemctl stop redis
systemctl status redis
```

---

## 七、常用Redis命令

### 7.1 服务管理
```bash
# 启动
redis-server /opt/bigdata/services/redis/redis.conf

# 停止（使用密码）
redis-cli -a redis123 shutdown

# 或者
kill -9 <redis_pid>
```

### 7.2 数据操作
```bash
# 连接
redis-cli -a redis123

# 字符串操作
set key value
get key

# 哈希操作
hset user:1 name "张三" age 25
hgetall user:1

# 列表操作
lpush list1 "a" "b" "c"
lrange list1 0 -1

# 集合操作
sadd set1 1 2 3 4
smembers set1

# 过期时间
setex key 60 value  # 60秒后过期
ttl key

# 删除
del key

# 清空所有数据（谨慎使用）
flushall
```

---

## 八、常见问题解决

### 8.1 编译失败
```bash
# 清理后重新编译
make distclean
make MALLOC=libc -j4

# 如果仍有问题，尝试降低优化级别
make CFLAGS="-O1" MALLOC=libc -j4
```

### 8.2 启动失败 - 权限问题
```bash
# 确保目录权限正确
sudo chown -R hadoop:hadoop /opt/bigdata/services/redis
sudo chown -R hadoop:hadoop /opt/bigdata/data/redis
sudo chown -R hadoop:hadoop /opt/bigdata/logs/redis
```

### 8.3 内存不足
```bash
# 修改配置文件中的maxmemory
vim /opt/bigdata/services/redis/redis.conf
# 减小maxmemory值，如：maxmemory 256mb
```

### 8.4 忘记密码
```bash
# 查看配置文件中的密码
grep requirepass /opt/bigdata/services/redis/redis.conf

# 或者在Redis客户端中查看（需要已连接）
config get requirepass
```

---

## 九、项目集成说明

本项目中Redis主要用于：
1. 缓存高频访问的用户标签数据
2. 存储热点用户画像结果
3. 临时计算结果缓存
4. 分布式锁（如果需要）

**Java集成示例（Spring Boot）：**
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
