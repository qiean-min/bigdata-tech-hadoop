# Kafka 0.10.2.2 部署指南

## 环境说明

- 操作系统：CentOS 7.9
- 运行用户：hadoop
- 安装目录：/opt/bigdata/services/kafka
- Kafka 版本：0.10.2.2（Scala 2.11 编译版）
- 部署模式：单节点伪分布式

***

## 前置依赖环境

- ✅ JDK 8 已安装并配置
- ✅ Zookeeper（Kafka 自带，无需单独安装）

***

## 部署步骤

### 步骤1：解压 Kafka

```bash
cd /opt/bigdata/software

# 解压（kafka_2.11-0.10.2.2 表示基于 Scala 2.11 编译的 Kafka 0.10.2.2）
tar -zxvf kafka_2.11-0.10.2.2.tgz -C /opt/bigdata/services/

cd /opt/bigdata/services
mv kafka_2.11-0.10.2.2 kafka

# 验证解压结果
ls -la kafka/
```

### 步骤2：配置环境变量

```bash
vim ~/.bashrc
```

添加以下内容：

```bash
# Kafka
export KAFKA_HOME=/opt/bigdata/services/kafka
export PATH=$PATH:$KAFKA_HOME/bin
```

生效配置：

```bash
source ~/.bashrc

# 验证
echo $KAFKA_HOME
# 应该输出：/opt/bigdata/services/kafka
```

### 步骤3：创建必要目录

```bash
# Kafka 数据目录（存储消息日志）
mkdir -p /opt/bigdata/data/kafka/kafka-logs

# ZooKeeper 数据目录
mkdir -p /opt/bigdata/data/kafka/zookeeper-data

# Kafka 日志目录
mkdir -p /opt/bigdata/logs/kafka
```

### 步骤4：配置 ZooKeeper（Kafka 自带）

```bash
cd $KAFKA_HOME/config

# 复制配置文件
cp zookeeper.properties zookeeper.properties.bak
vim zookeeper.properties
```

修改以下配置：

```properties
# ZooKeeper 数据目录
dataDir=/opt/bigdata/data/kafka/zookeeper-data

# ZooKeeper 客户端端口
clientPort=2181

# 监听地址（0.0.0.0 允许所有 IP 连接）
clientPortAddress=0.0.0.0

# 最大客户端连接数
maxClientCnxns=100
```

### 步骤5：配置 Kafka Server

```bash
cp server.properties server.properties.bak
vim server.properties
```

修改以下核心配置项：

```properties
# Broker ID（单节点设为 0）
broker.id=0

# 监听地址（0.0.0.0:9092 允许所有 IP 连接）
listeners=PLAINTEXT://0.0.0.0:9092

# 对外公布的地址（让生产者/消费者/知道连接到哪里）
advertised.listeners=PLAINTEXT://localhost:9092

# 消息日志存储目录
log.dirs=/opt/bigdata/data/kafka/kafka-logs

# ZooKeeper 连接地址
zookeeper.connect=localhost:2181

# ZooKeeper 连接超时时间（毫秒）
zookeeper.connection.timeout.ms=6000

# 每个 Topic 的默认分区数（单节点设为 1 即可）
num.partitions=1

# 每个分区的副本数（单节点设为 1 即可）
default.replication.factor=1

# 日志保留时间（小时），默认 168 小时 = 7 天
log.retention.hours=168

# 日志段文件大小（字节），默认 1G
log.segment.bytes=1073741824

# 日志检查间隔（毫秒）
log.retention.check.interval.ms=300000
```

### 步骤6：配置 Kafka 日志输出目录（可选）

```bash
cd $KAFKA_HOME/config
vim log4j.properties
```

修改日志目录配置：

```properties
# Kafka 日志目录
kafka.logs.dir=/opt/bigdata/logs/kafka

# 日志文件位置
log4j.appender.kafkaAppender.File=${kafka.logs.dir}/server.log
```

### 步骤7：启动 ZooKeeper（单节点模式）

```bash
# 后台启动 ZooKeeper
zookeeper-server-start.sh -daemon $KAFKA_HOME/config/zookeeper.properties

# 验证进程
jps
# 应该看到：QuorumPeerMain
```

验证 ZooKeeper 是否正常监听：

```bash
netstat -tlnp | grep 2181
# 应该看到 0.0.0.0:2181 或 :::2181 处于 LISTEN 状态
```

### 步骤8：启动 Kafka Server

```bash
# 等待 ZooKeeper 启动完成（约 10 秒），然后启动 Kafka
kafka-server-start.sh -daemon $KAFKA_HOME/config/server.properties

# 验证进程
jps
# 应该看到：QuorumPeerMain, Kafka
```

验证 Kafka 端口：

```bash
netstat -tlnp | grep 9092
# 应该看到 0.0.0.0:9092 处于 LISTEN 状态
```

### 步骤9：Kafka 功能验证

#### 9.1 创建测试 Topic

```bash
# 创建一个名为 test 的 Topic（1 分区，1 副本）
kafka-topics.sh --create --zookeeper localhost:2181 --replication-factor 1 --partitions 1 --topic test
```

#### 9.2 查看 Topic 列表

```bash
kafka-topics.sh --list --zookeeper localhost:2181
# 应该输出：test
```

#### 9.3 查看 Topic 详情

```bash
kafka-topics.sh --describe --zookeeper localhost:2181 --topic test
```

输出类似：

```
Topic:test	PartitionCount:1	ReplicationFactor:1	Configs:
	Topic: test	Partition: 0	Leader: 0	Replicas: 0	Isr: 0
```

#### 9.4 启动生产者发送测试消息

新开一个终端窗口：

```bash
kafka-console-producer.sh --broker-list localhost:9092 --topic test
```

进入生产者模式后，输入一些测试消息：

```
Hello Kafka!
This is a test message.
Big Data User Profile Project.
```

按 Ctrl+C 退出生产者。

#### 9.5 启动消费者接收消息

再开一个终端窗口：

```bash
# 从开头开始消费（--from-beginning）
kafka-console-consumer.sh --zookeeper localhost:2181 --topic test --from-beginning
```

应该能看到刚才发送的所有消息：

```
Hello Kafka!
This is a test message.
Big Data User Profile Project.
```

按 Ctrl+C 退出消费者。

### 步骤10：消费者 Group 验证（可选）

```bash
# 查看消费者 Group 列表
kafka-consumer-groups.sh --list --zookeeper localhost:2181

# 查看某个 Group 的消费情况
kafka-consumer-groups.sh --describe --zookeeper localhost:2181 --group console-consumer-xxx
```

***

## ⚠️ Kafka 部署常见问题

### 问题1：Kafka 启动失败，连接不到 ZooKeeper

**原因**：ZooKeeper 未启动或配置错误

**检查步骤**：

```bash
# 1. 确认 ZooKeeper 进程存在
jps | grep QuorumPeerMain

# 2. 检查 ZooKeeper 端口是否监听
netstat -tlnp | grep 2181

# 3. 检查 server.properties 中的 zookeeper.connect 配置
grep zookeeper.connect $KAFKA_HOME/config/server.properties
```

### 问题2：发送消息超时

**原因**：advertised.listeners 配置不正确

**解决方案**：确保 server.properties 中正确配置：

```properties
advertised.listeners=PLAINTEXT://localhost:9092
```

### 问题3：log.dirs 目录不存在或权限错误

```bash
# 确保目录存在且 hadoop 用户有权限
ls -la /opt/bigdata/data/kafka/kafka-logs/

# 如权限有问题，修复
chown -R hadoop:hadoop /opt/bigdata/data/kafka/
chown -R hadoop:hadoop /opt/bigdata/logs/kafka/
```

### 问题4：Kafka 进程启动但无日志输出

检查 log4j.properties 中的日志目录配置，确保目录存在且可写。

***

## 📊 Kafka 常用管理命令

### Topic 管理

```bash
# 创建 Topic
kafka-topics.sh --create --zookeeper localhost:2181 --replication-factor 1 --partitions 1 --topic topic_name

# 查看所有 Topic
kafka-topics.sh --list --zookeeper localhost:2181

# 查看 Topic 详情
kafka-topics.sh --describe --zookeeper localhost:2181 --topic topic_name

# 删除 Topic（慎用）
kafka-topics.sh --delete --zookeeper localhost:2181 --topic topic_name
```

### 生产者 & 消费者

```bash
# 控制台生产者
kafka-console-producer.sh --broker-list localhost:9092 --topic topic_name

# 控制台消费者（从开头消费）
kafka-console-consumer.sh --zookeeper localhost:2181 --topic topic_name --from-beginning

# 控制台消费者（从最新位置消费，即新启动后只消费新消息）
kafka-console-consumer.sh --zookeeper localhost:2181 --topic topic_name
```

### 查看 Consumer Group

```bash
# 列出所有 Consumer Group
kafka-consumer-groups.sh --list --zookeeper localhost:2181

# 查看某个 Group 的消费详情和 Offset
kafka-consumer-groups.sh --describe --zookeeper localhost:2181 --group group_name
```

***

## 🛑 停止服务

```bash
# 1. 先停止 Kafka
kafka-server-stop.sh

# 2. 再停止 ZooKeeper
zookeeper-server-stop.sh

# 3. 验证进程已停止
jps
# QuorumPeerMain 和 Kafka 进程应该消失
```

***

## 🔄 重启服务流程

```bash
# 1. 先停止旧的 Kafka
kafka-server-stop.sh

# 2. 停止 ZooKeeper
zookeeper-server-stop.sh

# 3. 等待几秒

# 4. 重新启动 ZooKeeper
zookeeper-server-start.sh -daemon $KAFKA_HOME/config/zookeeper.properties

# 5. 等待 10 秒后启动 Kafka
sleep 10
kafka-server-start.sh -daemon $KAFKA_HOME/config/server.properties

# 6. 验证进程
jps
```

***

## ✅ 部署检查清单

- [ ] Kafka 压缩包已解压到 /opt/bigdata/services/kafka
- [ ] 环境变量已配置到 \~/.bashrc 并生效
- [ ] 数据目录（kafka-logs、zookeeper-data）已创建
- [ ] 日志目录 /opt/bigdata/logs/kafka 已创建
- [ ] zookeeper.properties 已正确配置 dataDir
- [ ] server.properties 已正确配置（broker.id、listeners、log.dirs、zookeeper.connect）
- [ ] ZooKeeper 启动成功（QuorumPeerMain 进程存在）
- [ ] Kafka Server 启动成功（Kafka 进程存在）
- [ ] 端口 2181 和 9092 正常监听
- [ ] 可以成功创建 Topic
- [ ] 生产者可以发送消息
- [ ] 消费者可以接收消息

***

## 💡 集成说明

本项目中 Kafka 主要用于：

1. 实时接收用户行为日志（如点击、浏览、下单等）
2. 将行为日志流式传输给 Spark Streaming 进行实时计算
3. 与用户画像系统集成，实时更新用户标签和分层

> **最后更新**：2026-04-23
> **环境**：CentOS 7.9, JDK 8, Kafka 0.10.2.2 for Scala 2.11

