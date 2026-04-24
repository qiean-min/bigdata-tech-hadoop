# Spark 1.6.3 部署指南

## 环境说明
- 操作系统：CentOS 7.9
- 运行用户：hadoop
- 安装目录：/opt/bigdata/services/spark
- 部署模式：本地模式（Local Mode）+ YARN（伪分布式）

---

## 前置依赖环境

- ✅ JDK 8 已安装并配置
- ✅ Hadoop 2.6.5 已安装并启动（HDFS + YARN）

---

## 部署步骤

### 步骤1：解压 Spark

```bash
cd /opt/bigdata/software

# 解压（注意：spark-1.6.3-bin-hadoop2.6 表示兼容 Hadoop 2.6.x）
tar -zxvf spark-1.6.3-bin-hadoop2.6.tgz -C /opt/bigdata/services/

cd /opt/bigdata/services
mv spark-1.6.3-bin-hadoop2.6 spark

# 验证解压结果
ls -la spark/
```

### 步骤2：配置环境变量

```bash
vim ~/.bashrc
```

添加以下内容：

```bash
# Spark
export SPARK_HOME=/opt/bigdata/services/spark
export PATH=$PATH:$SPARK_HOME/bin:$SPARK_HOME/sbin

# Spark 配置（可选，优化本地模式性能）
export SPARK_LOCAL_DIRS=/opt/bigdata/services/spark/tmp
export SPARK_WORKER_DIR=/opt/bigdata/services/spark/work
export SPARK_LOG_DIR=/opt/bigdata/logs/spark
```

生效配置：

```bash
source ~/.bashrc

# 验证
echo $SPARK_HOME
# 应该输出：/opt/bigdata/services/spark
```

### 步骤3：创建必要目录

```bash
mkdir -p /opt/bigdata/services/spark/tmp
mkdir -p /opt/bigdata/services/spark/work
mkdir -p /opt/bigdata/logs/spark
```

### 步骤4：配置 spark-env.sh

```bash
cd $SPARK_HOME/conf

# 从模板复制
cp spark-env.sh.template spark-env.sh

vim spark-env.sh
```

添加以下内容：

```bash
export JAVA_HOME=/opt/bigdata/services/jdk8
export HADOOP_HOME=/opt/bigdata/services/hadoop
export HADOOP_CONF_DIR=$HADOOP_HOME/etc/hadoop
export YARN_CONF_DIR=$HADOOP_HOME/etc/hadoop

# Spark Master 配置（伪分布式模式）
export SPARK_MASTER_IP=localhost
export SPARK_MASTER_PORT=7077
export SPARK_MASTER_WEBUI_PORT=8080

# Worker 配置（根据虚拟机内存调整）
export SPARK_WORKER_MEMORY=1g
export SPARK_WORKER_CORES=1
export SPARK_WORKER_INSTANCES=1

# Driver 内存
export SPARK_DRIVER_MEMORY=1g

# 日志目录
export SPARK_LOG_DIR=/opt/bigdata/logs/spark
```

### 步骤5：配置 spark-defaults.conf

```bash
cp spark-defaults.conf.template spark-defaults.conf
vim spark-defaults.conf
```

添加以下内容：

```properties
# 运行模式（本地模式，使用所有 CPU 核心）
spark.master                     local[*]

# 序列化方式（推荐使用 Kryo，性能更好）
spark.serializer                 org.apache.spark.serializer.KryoSerializer

# Driver 内存
spark.driver.memory              1g

# Executor 内存（YARN 模式下生效）
spark.executor.memory            512m

# 临时目录
spark.local.dir                  /opt/bigdata/services/spark/tmp

# 事件日志（可选，用于 History Server）
spark.eventLog.enabled           true
spark.eventLog.dir               hdfs://localhost:9000/spark-history

# YARN 配置
spark.yarn.jars                  hdfs://localhost:9000/spark-jars/*
spark.yarn.am.memory             512m
```

### 步骤6：配置日志级别（可选，减少日志输出）

```bash
cp log4j.properties.template log4j.properties
vim log4j.properties
```

找到以下行，将 INFO 改为 WARN：

```properties
log4j.rootCategory=WARN, console
```

这样可以减少控制台的 INFO 日志输出，方便查看程序结果。

### 步骤7：在 HDFS 上创建 Spark 相关目录（用于 History Server 和 YARN 模式）

```bash
# 创建 Spark 事件日志目录
hdfs dfs -mkdir -p /spark-history
hdfs dfs -mkdir -p /spark-jars

# 上传 Spark 的 jar 包到 HDFS（YARN 模式需要）
hdfs dfs -put $SPARK_HOME/lib/*.jar /spark-jars/

# 验证
hdfs dfs -ls /spark-jars/ | head -10
```

### 步骤8：启动 Spark 服务（伪分布式模式）

#### 方法 A：独立模式（Standalone）启动 Master 和 Worker

```bash
# 启动 Master
$SPARK_HOME/sbin/start-master.sh

# 启动 Worker（连接到本地 Master）
$SPARK_HOME/sbin/start-slave.sh spark://localhost:7077

# 验证进程
jps
# 应该看到：Master Worker
```

Web UI 访问：`http://localhost:8080` （Spark Master Web UI）

#### 方法 B：使用本地模式（推荐，学习和测试用）

不需要启动单独的 Master/Worker 进程，直接通过 Spark Shell 运行即可，最简单！

### 步骤9：Spark Shell 测试

```bash
# 启动 Spark Shell（默认本地模式）
spark-shell
```

启动成功后，会看到 Scala 提示符：

```
scala>
```

在 Spark Shell 中执行简单测试：

```scala
# 1. 简单 Parallelize 测试
val data = sc.parallelize(1 to 100)
val count = data.count()
println(s"Count result = $count")
# 应该输出：Count result = 100

# 2. 读取 HDFS 文件
val textFile = sc.textFile("hdfs://localhost:9000/test/*.txt")
val lineCount = textFile.count()
println(s"Line count = $lineCount")

# 3. WordCount 简单测试
val wordCount = textFile.flatMap(_.split(" ")).map((_, 1)).reduceByKey(_ + _)
wordCount.collect().foreach(println)

# 退出 Spark Shell
:quit
```

---

## Spark on YARN 配置（可选，建议配置）

### 步骤1：确保 Hadoop YARN 已启动

```bash
# 如未启动，先启动 YARN
start-yarn.sh

jps
# 应该看到：ResourceManager、NodeManager
```

### 步骤2：提交测试任务到 YARN

```bash
# 用 YARN client 模式启动 Spark Shell（这样可以在客户端看到输出）
spark-shell --master yarn --deploy-mode client --num-executors 1 --executor-memory 512m --executor-cores 1
```

参数说明：
- `--master yarn`：使用 YARN 作为资源管理器
- `--deploy-mode client`：客户端模式，Driver 运行在本地
- `--num-executors 1`：启动 1 个 Executor
- `--executor-memory 512m`：每个 Executor 内存 512m
- `--executor-cores 1`：每个 Executor 使用 1 个 CPU 核心

在 Hadoop YARN 的 Web UI：`http://localhost:8088` 可以查看 Spark 应用是否正常运行。

### 步骤3：提交 SparkPi 示例

```bash
# 运行 Spark 自带的示例（SparkPi）
spark-submit --class org.apache.spark.examples.SparkPi --master yarn --deploy-mode client --executor-memory 512m --num-executors 1 $SPARK_HOME/lib/spark-examples-*.jar 10
```

---

## ⚠️ Spark 部署常见问题

### 问题1：Spark Shell 启动慢

- 确认 JDK 版本是 1.8
- 检查 Hosts 文件配置

```bash
java -version
# 应该输出 openjdk version "1.8.0_xxx"
```

### 问题2：YARN 模式连接不到 ResourceManager

**原因**：HADOOP_CONF_DIR 或 YARN_CONF_DIR 未配置

**解决方案**：

确保 spark-env.sh 配置了：

```bash
export HADOOP_CONF_DIR=$HADOOP_HOME/etc/hadoop
export YARN_CONF_DIR=$HADOOP_HOME/etc/hadoop
```

### 问题3：Executor 内存不足导致失败

**原因**：虚拟机内存不足，Spark 任务 OOM

**解决方案**：

1. 调低 spark-defaults.conf 中的内存：

```properties
spark.executor.memory            512m
spark.driver.memory              512m
```

2. 提交任务时指定更小的内存：

```bash
spark-submit --executor-memory 256m ...
```

3. 检查虚拟机内存：

```bash
free -h
```

### 问题4：HDFS 连不上

- 检查 HADOOP_CONF_DIR 配置正确
- 确保 NameNode 已启动，端口 9000
- 测试 HDFS 命令：

```bash
hdfs dfs -ls /
```

---

## 常用 Spark 命令

### 1. Spark Shell

```bash
# 本地模式
spark-shell --master local[*]

# YARN 客户端模式
spark-shell --master yarn --deploy-mode client --num-executors 1 --executor-memory 512m
```

### 2. Spark Submit 提交任务

```bash
spark-submit --class 主类全限定名 --master 运行模式 jar包路径 [参数]

# 示例：运行 SparkPi
spark-submit --master local[*] --class org.apache.spark.examples.SparkPi $SPARK_HOME/lib/spark-examples-*.jar 10
```

### 3. Spark History Server（可选）

```bash
# 启动 History Server（需先配置 spark.eventLog.enabled=true）
$SPARK_HOME/sbin/start-history-server.sh
# Web UI: http://localhost:18080
```

### 4. 停止 Spark 集群（独立模式）

```bash
$SPARK_HOME/sbin/stop-slave.sh
$SPARK_HOME/sbin/stop-master.sh
```

---

## ✅ 部署检查清单

- [ ] Spark 压缩包已解压到 /opt/bigdata/services/spark
- [ ] 环境变量已配置到 ~/.bashrc 并生效
- [ ] 必要目录已创建（tmp、work、logs）
- [ ] spark-env.sh 已配置 JAVA_HOME、HADOOP_HOME 等
- [ ] spark-defaults.conf 已正确配置
- [ ] HDFS 的 Spark 目录已创建
- [ ] Spark Shell 可以正常启动
- [ ] 基本 RDD 操作（如 count）可以正常执行
- [ ] （可选）Spark 独立模式 Master 和 Worker 启动成功
- [ ] （可选）Spark on YARN 可以提交任务
- [ ] Spark Web UI 可以正常访问

---

> **最后更新**：2026-04-23
> **环境**：CentOS 7.9, JDK 8, Hadoop 2.6.5
