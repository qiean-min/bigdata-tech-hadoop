# 快速开始指南

本指南帮助你在 CentOS 7.9 虚拟机上从零部署所有大数据组件，并在 Windows 11 宿主机上开发项目代码。

---

## 环境架构

| 环境 | 用途 | 说明 |
|------|------|------|
| Windows 11（宿主机） | 代码开发、Git 版本管理 | SpringBoot Java、Spark Scala/Java |
| CentOS 7.9（虚拟机） | 运行所有大数据组件 | 运行用户：hadoop |

### 虚拟机基本信息

- 默认用户：nvwang（有 sudo 权限）
- 运行用户：hadoop（需新建）
- 软件包目录：`/opt/bigdata/software/`
- 安装目录：`/opt/bigdata/install/`（部分组件在 `/opt/bigdata/services/`）
- 数据目录：`/opt/bigdata/data/`
- 日志目录：`/opt/bigdata/logs/`

---

## 第一步：系统基础配置

以下操作在虚拟机中执行。

### 1.1 创建 hadoop 用户

```bash
# 在 nvwang 用户下执行
sudo useradd hadoop
sudo passwd hadoop
# 设置密码：hadoop123

# 配置 sudo 免密
sudo bash -c 'echo "hadoop ALL=(ALL) NOPASSWD:ALL" >> /etc/sudoers'

# 创建目录并修改权限
sudo mkdir -p /opt/bigdata/{install,services,software,data,logs,jars,scripts}
sudo chown -R hadoop:hadoop /opt/bigdata

# 切换到 hadoop 用户
su - hadoop
```

### 1.2 系统环境与依赖

```bash
# 安装必要工具和编译依赖
sudo yum install -y gcc gcc-c++ make cmake autoconf automake libtool
sudo yum install -y wget curl net-tools vim lrzsz unzip zip
sudo yum install -y libaio libaio-devel numactl numactl-devel

# 关闭防火墙（开发环境）
sudo systemctl stop firewalld
sudo systemctl disable firewalld

# 关闭 SELinux
sudo setenforce 0
sudo sed -i 's/SELINUX=enforcing/SELINUX=disabled/g' /etc/selinux/config

# 配置系统资源限制
sudo bash -c 'cat >> /etc/security/limits.conf << EOF
* soft nofile 65536
* hard nofile 65536
* soft nproc 65536
* hard nproc 65536
EOF'
```

### 1.3 下载软件包

将所有软件包下载到 `/opt/bigdata/software/`。下载命令详见 [DOWNLOAD_LINKS.md](DOWNLOAD_LINKS.md)。

---

## 第二步：部署各组件

**推荐部署顺序**（组件间存在依赖关系，请按此顺序操作）：

1. JDK 8 — 所有组件的基础
2. Hadoop 2.6.5 — HDFS 存储 + YARN 调度
3. MySQL 5.7 — Hive 元数据存储
4. Hive 1.1.1 — 数据仓库（依赖 Hadoop + MySQL）
5. Maven 3.6.3 — 项目编译构建
6. Spark 1.6.3 — 计算引擎
7. Kafka 0.10.2.2 — 消息队列
8. Redis 6.2.14 — 缓存
9. Elasticsearch 6.8.23 — 日志存储
10. Kibana 6.8.23 — 日志可视化
11. XXL-Job 2.3.1 — 任务调度

> 每个组件的详细部署步骤和踩坑点，请参考对应的独立部署文档（见下方"部署文档索引"）。

### 通用解压命令

所有 tar.gz 包的解压方式相同，以 JDK 为例：

```bash
cd /opt/bigdata/software
tar -zxvf OpenJDK8U-jdk_x64_linux_hotspot_8u482b08.tar.gz -C /opt/bigdata/install/
cd /opt/bigdata/install
mv jdk8u482-b08 jdk8
```

### 各组件部署路径

| 组件 | 软件包 | 安装目录 |
|------|--------|----------|
| JDK 8 | OpenJDK8U-jdk_x64_linux_hotspot_8u482b08.tar.gz | `/opt/bigdata/install/jdk8` |
| Hadoop | hadoop-2.6.5.tar.gz | `/opt/bigdata/install/hadoop-2.6.5` |
| MySQL | mysql-5.7.33-linux-glibc2.12-x86_64.tar.gz | `/opt/bigdata/install/mysql-5.7` |
| Hive | apache-hive-1.1.1-bin.tar.gz | `/opt/bigdata/install/hive-1.1.1` |
| Spark | spark-1.6.3-bin-hadoop2.6.tgz | `/opt/bigdata/install/spark-1.6.3` |
| Kafka | kafka_2.11-0.10.2.2.tgz | `/opt/bigdata/install/kafka-0.10.2.2` |
| Redis | redis-6.2.14.tar.gz | `/opt/bigdata/services/redis` |
| Elasticsearch | elasticsearch-6.8.23.tar.gz | `/opt/bigdata/install/elasticsearch-6.8.23` |
| Kibana | kibana-6.8.23-linux-x86_64.tar.gz | `/opt/bigdata/install/kibana-6.8.23` |
| XXL-Job | xxl-job-2.3.1.tar.gz | `/opt/bigdata/install/xxl-job-2.3.1` |

### 部署文档索引

| 组件 | 文档 | 关键踩坑点 |
|------|------|------------|
| JDK 8 | [JDK8_DEPLOYMENT.md](JDK8_DEPLOYMENT.md) | — |
| Hadoop | [HADOOP_DEPLOYMENT.md](HADOOP_DEPLOYMENT.md) | Web UI 绑定地址 |
| MySQL | [MYSQL_DEPLOYMENT.md](MYSQL_DEPLOYMENT.md) | SELinux、权限、密码重置 |
| Hive | [HIVE_DEPLOYMENT.md](HIVE_DEPLOYMENT.md) | jline 冲突、变量未解析、MySQL 权限 |
| Maven | [MAVEN_DEPLOYMENT.md](MAVEN_DEPLOYMENT.md) | 镜像源配置 |
| Spark | [SPARK_DEPLOYMENT.md](SPARK_DEPLOYMENT.md) | 模式选择、依赖冲突 |
| Kafka | [KAFKA_DEPLOYMENT.md](KAFKA_DEPLOYMENT.md) | ZooKeeper 配置 |
| Redis | [REDIS_DEPLOYMENT.md](REDIS_DEPLOYMENT.md) | CentOS 7 gcc 编译 |
| ELK | [ELK_DEPLOYMENT.md](ELK_DEPLOYMENT.md) | root 启动限制、vm.max_map_count |
| XXL-Job | [XXL_JOB_DEPLOYMENT.md](XXL_JOB_DEPLOYMENT.md) | 源码编译、数据库初始化 |

---

## 第三步：验证环境

### 进程验证

```bash
jps
# 预期进程：
# NameNode, DataNode, SecondaryNameNode  (Hadoop HDFS)
# ResourceManager, NodeManager           (Hadoop YARN)
# QuorumPeerMain                          (ZooKeeper)
# Kafka                                   (Kafka)
# Elasticsearch                           (ES)
# RunJar                                  (Hive Metastore)
```

### Web UI 验证

| 组件 | 地址 | 账号/密码 |
|------|------|-----------|
| HDFS NameNode | http://虚拟机IP:50070 | — |
| YARN ResourceManager | http://虚拟机IP:8088 | — |
| Elasticsearch | http://虚拟机IP:9200 | — |
| Kibana | http://虚拟机IP:5601 | — |
| XXL-Job Admin | http://虚拟机IP:8080/xxl-job-admin | admin / 123456 |

### 端口一览

| 组件 | 端口 | 用途 |
|------|------|------|
| HDFS | 9000 / 50070 | RPC / Web UI |
| YARN | 8032 / 8088 | RPC / Web UI |
| MySQL | 3306 | 数据库 |
| Hive | 10000 / 9083 | JDBC / Metastore |
| Spark | 7077 | Master |
| Kafka | 9092 | Broker |
| ZooKeeper | 2181 | 协调服务 |
| Redis | 6379 | 缓存 |
| Elasticsearch | 9200 | REST API |
| Kibana | 5601 | Web UI |
| XXL-Job Admin | 8080 | 调度中心 |

---

## 第四步：数据上传

### 原始数据目录

```
/opt/bigdata/data/
├── user/          # 用户基础数据 (user_info.csv)
└── behavior/      # 用户行为数据 (user_behavior.csv, user_order.csv)
```

### 从 Windows 上传到虚拟机

```powershell
# PowerShell 中执行
scp D:\本地数据路径\*.csv hadoop@虚拟机IP:/opt/bigdata/data/user/
```

### 导入 HDFS

```bash
hdfs dfs -mkdir -p /user/hive/warehouse/user_profile.db/
hdfs dfs -put /opt/bigdata/data/user/*.csv /user/hive/warehouse/user_profile.db/
```

---

## 第五步：项目编译与运行

### 5.1 上传源码到虚拟机

```powershell
# Windows PowerShell
cd d:\bigdata-project\bigdata-tech-hadoop
scp -r spark-etl hadoop@虚拟机IP:~
scp -r springboot-userprofile hadoop@虚拟机IP:~
```

### 5.2 编译

```bash
# 在虚拟机 hadoop 用户下
sudo mv ~/spark-etl /opt/bigdata/
sudo mv ~/springboot-userprofile /opt/bigdata/
sudo chown -R hadoop:hadoop /opt/bigdata/spark-etl /opt/bigdata/springboot-userprofile

# 编译 spark-etl
cd /opt/bigdata/spark-etl && mvn clean package -DskipTests
cp target/spark-etl-1.0-SNAPSHOT-jar-with-dependencies.jar /opt/bigdata/jars/spark-etl.jar

# 编译 springboot-userprofile
cd /opt/bigdata/springboot-userprofile && mvn clean package -DskipTests
cp target/userprofile-1.0-SNAPSHOT.jar /opt/bigdata/jars/userprofile-1.0-SNAPSHOT.jar
```

### 5.3 数据流水线执行

```bash
# 1. Kafka 生产者（发送模拟订单数据）
spark-submit --class com.bigdata.etl.KafkaOrderProducer --master local[*] /opt/bigdata/jars/spark-etl.jar

# 2. Kafka 消费者（新终端）
spark-submit --class com.bigdata.etl.KafkaOrderConsumer --master local[*] /opt/bigdata/jars/spark-etl.jar

# 3. ETL：Hive 三层 + 特征工程 + MySQL + Redis
spark-submit --class com.bigdata.etl.UserProfileETL --master local[*] /opt/bigdata/jars/spark-etl.jar

# 4. SVM 模型训练
spark-submit --class com.bigdata.etl.UserConsumePredict --master local[*] /opt/bigdata/jars/spark-etl.jar
```

详细的服务启停和验证命令请参考 [COMMAND_REFERENCE.md](COMMAND_REFERENCE.md)。

---

## 常见问题

### SSH 连接失败
- 检查虚拟机网络（桥接模式推荐）
- 确认 sshd 运行：`sudo systemctl status sshd`
- 确认防火墙已关闭：`sudo systemctl stop firewalld`

### Hadoop 进程启动失败
- 检查 Java 环境：`java -version`
- 查看日志：`$HADOOP_HOME/logs/`
- 重新格式化 NameNode（**会丢失数据**）：`hdfs namenode -format`

### MySQL 初始化失败
- 确保卸载了 mariadb：`sudo yum remove -y mariadb-libs`
- 检查数据目录权限
- 查看错误日志：`/opt/bigdata/install/mysql-5.7/data/localhost.err`

更多问题请参考 [TROUBLESHOOTING.md](TROUBLESHOOTING.md)。

---

## 默认账号密码

| 组件 | 账号 | 密码 |
|------|------|------|
| MySQL root | root | root123 |
| MySQL hive | hive | hive123 |
| Redis | — | redis123 |
| XXL-Job Admin | admin | 123456 |
