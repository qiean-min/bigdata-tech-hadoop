# 大数据用户画像系统

> 《大数据开发实战》课程期末综合实践项目

基于单机 CentOS 7.9 虚拟机部署全套大数据组件，实现用户标签化、用户分层及消费能力预测，覆盖**数据采集 → 数仓构建 → 特征工程 → 模型训练 → 服务暴露 → 任务调度 → 日志监控**全流程。Windows 宿主机做代码开发，虚拟机运行所有大数据服务。

---

# 一、环境搭建

## 1.1 技术栈选型

我按照老师的标准，以以下版本为基准进行部署：

| 层级 | 组件 | 版本 | 用途 |
|------|------|------|------|
| 基础环境 | JDK | 8 | Java 运行环境 |
| 基础环境 | Maven | 3.6.3 | 项目构建工具 |
| 基础环境 | MySQL | 5.7.33 | 结构化数据存储 |
| 基础环境 | MySQL JDBC | 5.1.49 | 数据库连接驱动 |
| 基础环境 | Redis | 6.2.14 | 热点数据缓存 |
| 大数据组件 | Hadoop | 2.6.5 | 分布式存储（伪分布式） |
| 大数据组件 | Hive | 1.1.1 | 离线数仓与数据统计 |
| 大数据组件 | Spark | 1.6.3 | 数据计算与机器学习 |
| 大数据组件 | Kafka | 0.10.2.2 | 实时数据传输 |
| 任务/日志 | XXL-Job | 2.3.1 | 任务调度 |
| 任务/日志 | Elasticsearch | 6.8.23 | 日志存储与检索 |
| 任务/日志 | Logstash | 6.8.23 | 日志采集与处理 |
| 任务/日志 | Kibana | 6.8.23 | 日志可视化 |

## 1.2 双环境架构

| 环境 | 用途 | 说明 |
|------|------|------|
| Windows 11（宿主机） | 代码开发、Git 版本管理 | SpringBoot Java、Spark Scala/Java |
| CentOS 7.9（虚拟机） | 运行所有大数据组件 | 运行用户：hadoop，安装目录：`/opt/bigdata/` |

## 1.3 目录规划

我统一把源安装包放在 `/opt/bigdata/software/` 下，解压后的软件放在 `/opt/bigdata/services/` 下。大部分的大数据组件包括 ELK、XXL-Job 都会有日志产生，我统一把日志放在 `/opt/bigdata/logs/` 下。实验需要用到的数据集（CSV 文件）通过 scp 从本地复制到 CentOS 的 `/opt/bigdata/data/` 目录下。

```
/opt/bigdata/
├── software/          # 源安装包（tar.gz、jar 等）
├── services/          # 解压后的各组件目录
│   ├── hadoop/
│   ├── hive/
│   ├── spark/
│   ├── kafka/
│   ├── redis/
│   ├── mysql/
│   ├── elasticsearch/
│   ├── logstash/
│   ├── kibana/
│   └── xxl-job/
├── data/              # 数据文件（CSV、MySQL 数据等）
├── logs/              # 统一日志目录
└── jars/              # 项目 JAR 包
```

## 1.4 遇到的第一个困难：组件下载

遇到的首要问题就是下载问题。首先是清华源/中科大源不支持 wget 直接获取大数据组件（Spark、Kafka），会报 **403 Forbidden 错误**。所以我给 wget 命令前加了 UA 参数。尝试了很多源后，大部分国内镜像源均不支持以上版本，因为这些版本都相对较旧。只有 Apache Archive 这个官方归档仓库中，有 Spark、Kafka、Hadoop 等过时版本的大数据组件的二进制包。ELK 的组件官网支持较好，所有版本都可以找到并下载。至于 Redis 和 XXL-Job，这两个软件需要自己编译。

**Redis 编译**相对简单（Linux 系统自带有 GCC 编译工具集），只需要下载源码后执行 `make MALLOC=libc` 即可。CentOS 7 的 glibc 版本较低，需要加 `MALLOC=libc` 参数，否则默认的 jemalloc 会编译失败。

**XXL-Job 编译**需要寻找合适的 Maven 仓库版本，需要提前安装 Maven。然后使用 Maven 对 XXL-Job 进行编译构建：`mvn clean package -DskipTests`。

下载时通用的 wget 命令格式：

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" [下载链接]
```

> 详细的下载链接见 [DOWNLOAD_LINKS.md](docs/DOWNLOAD_LINKS.md)

## 1.5 遇到的第二个困难：组件部署

第二个问题就是各个组件的部署问题。先抛开需要自行编译的 Redis 和 XXL-Job 不谈，大部分组件都是官方或者镜像站预编译好的对应平台的二进制包，下载下来就是可以直接在 CentOS 中运行的。所以前面的部署都很简单，直接使用 **tar -zxvf** 命令解压即可。

但部署这些组件会遇到各种问题，下面是几个典型的踩坑点：

### MySQL 部署

MySQL 需要单独设置自己的 mysql 用户（并配置 sudo 无密码）。CentOS 的安全防护 **SELinux** 也会阻止 MySQL 数据库的初始化，导致初始化失败。解决方案是在初始化前临时关闭 SELinux：

```bash
sudo setenforce 0
# 或永久关闭：修改 /etc/selinux/config 中 SELINUX=permissive
```

> 详见 [MYSQL_DEPLOYMENT.md](docs/MYSQL_DEPLOYMENT.md)

### Hadoop 部署

在部署 Hadoop 时，一切都配置好了，我想访问 Hadoop 的 Web UI，但是却无法访问。问题出在 CentOS 的防火墙状态——需要关闭防火墙：

```bash
sudo systemctl stop firewalld
sudo systemctl disable firewalld
```

此外，YARN 的 ResourceManager Web UI 默认绑定 127.0.0.1，需要改为 `0.0.0.0:8088` 才能从宿主机访问。

> 详见 [HADOOP_DEPLOYMENT.md](docs/HADOOP_DEPLOYMENT.md)

### Hive 部署

在配置 Hive 时，出现了 Hive 和 MySQL 的连接问题。我需要先在 MySQL 中创建一个 Hive 用户并授权：

```sql
CREATE USER 'hive'@'localhost' IDENTIFIED BY 'hive123';
CREATE USER 'hive'@'%' IDENTIFIED BY 'hive123';
GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'localhost';
GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'%';
FLUSH PRIVILEGES;
```

此外还有两个经典问题：
- **jline 版本冲突**：Hadoop 2.6.5 自带 jline-0.9.94.jar，Hive 1.1.1 需要 jline-2.12.jar，需要替换 Hadoop 的 jline 包
- **系统变量未解析**：Hive 的 `hive-site.xml` 中 `${system:java.io.tmpdir}` 无法解析，需要显式配置临时目录路径

> 详见 [HIVE_DEPLOYMENT.md](docs/HIVE_DEPLOYMENT.md)

### ELK 部署

Elasticsearch 不能以 root 用户启动，必须使用 hadoop 用户。另外需要设置内核参数 `vm.max_map_count=262144`，否则 ES 启动会报错。

> 详见 [ELK_DEPLOYMENT.md](docs/ELK_DEPLOYMENT.md)

### 部署顺序

所有组件有依赖关系，必须按以下顺序部署：

```
JDK 8 → Hadoop → MySQL → Hive → Maven → Spark → Kafka → Redis → Elasticsearch → Kibana → XXL-Job
```

部署完成后，需要对数据库进行一些初始化操作（创建数据库、用户、授权等），还要确保各个目录的所有权以及文件权限正确。

---

# 二、系统架构设计

## 2.1 整体架构

本系统采用分层架构，从数据采集到最终服务暴露，共分为七个核心环节：

```
┌─────────────────────────────────────────────────────────────────────┐
│                        大数据用户画像系统                            │
├──────────┬──────────┬──────────┬──────────┬──────────┬──────────────┤
│  数据采集  │  数仓构建  │  特征工程  │  模型训练  │  服务暴露  │  任务调度/监控  │
│          │          │          │          │          │              │
│ Kafka    │ Hive     │ Spark    │ Spark    │ Spring   │ XXL-Job      │
│ Producer │ ODS→DWD  │ SQL      │ MLlib    │ Boot     │              │
│ →        │ →DWS     │ ETL      │ SVM      │ REST API │ ELK          │
│ Kafka    │          │          │          │          │              │
│ Consumer │          │          │          │          │              │
└──────────┴──────────┴──────────┴──────────┴──────────┴──────────────┘
         │            │            │            │
         ▼            ▼            ▼            ▼
    ┌─────────┐  ┌─────────┐  ┌─────────┐  ┌─────────┐
    │  Kafka  │  │  Hive   │  │  MySQL  │  │  Redis  │
    │  Topic  │  │ 数仓三层 │  │ 持久存储 │  │ 热点缓存 │
    └─────────┘  └─────────┘  └─────────┘  └─────────┘
```

## 2.2 数据流水线

整个数据流水线的执行顺序如下：

```
1. KafkaOrderProducer  → 读 CSV 发送到 Kafka topic "order_events"
2. KafkaOrderConsumer  → Spark Streaming 消费 Kafka，写入 Hive ODS 表
3. UserProfileETL      → ODS→DWD(清洗)→DWS(标签)，结果写入 MySQL + Redis
4. UserConsumePredict  → 从 DWS 读标签，SVM 二分类训练，结果写入 MySQL + Redis
```

- 步骤 1 和 2 需同时运行（Producer 先启动）
- 步骤 3 依赖步骤 2 完成
- 步骤 4 依赖步骤 3

## 2.3 Hive 数仓三层模型

数据库 `userprofile`，采用经典的三层数仓架构：

| 层级 | 表名 | 说明 |
|------|------|------|
| ODS（原始层） | `ods_user_orders` / `ods_user_orders_streaming` | 原始订单数据，保留全量字段 |
| DWD（明细层） | `dwd_user_orders` | 清洗后数据：空值填充、去重、过滤无效记录 |
| DWS（汇总层） | `dws_user_tags` | 用户标签 + 聚合特征（按 user_id 聚合） |
| 预测结果 | `user_consume_predictions` | SVM 模型预测结果 |

数据从 ODS 到 DWD 的清洗规则：
- 空值填充：金额为空填 0.0，时间为空填 "1970-01-01 00:00:00"
- 金额保留两位小数
- 去除重复记录
- 过滤掉 user_id 为空或金额 ≤ 0 的无效记录

数据从 DWD 到 DWS 的聚合规则：
- 按 user_id 分组，统计订单数、总消费、平均消费、购买商品数
- 生成消费等级标签：consume_level（高/中/低）
- 生成活跃等级标签：active_level（高/中/低）
- 生成价格敏感度标签：price_level（高/中/低）

## 2.4 存储架构

系统采用 **MySQL + Redis** 双存储架构：

- **MySQL**：持久化存储，作为数据源头
- **Redis**：热点数据缓存，提供快速查询

SpringBoot 服务查询时采用 **Redis 优先 → MySQL 回查** 策略：
1. 先查 Redis，命中则直接返回
2. Redis 未命中则查 MySQL
3. MySQL 查到后回填 Redis（TTL 3600s）

## 2.5 Redis 数据格式

Spark ETL 使用 Jedis Pipeline 写入 Hash，SpringBoot 使用 StringRedisSerializer 读取，两边格式一致：

| Key 模式 | 类型 | 字段 |
|----------|------|------|
| `user:tag:{userId}` | Hash | userId, userName, age, ageLevel, gender, activeLevel, totalAmount, consumeLevel |
| `user:predict:{userId}` | Hash | userId, predictResult, predictProbability |

TTL 由 `AppConfig.REDIS_TTL_SECONDS`（3600s）控制。

---

# 三、核心模块实现

## 3.1 数据采集模块（Kafka）

### KafkaOrderProducer

`KafkaOrderProducer` 是数据流水线的起点，负责将本地 CSV 文件中的订单数据发送到 Kafka。

**实现逻辑：**
1. 创建 Kafka Producer，连接 `localhost:9092`
2. 逐行读取 `/opt/bigdata/data/` 下的 5 个 CSV 文件
3. 每行以分号 `;` 分隔，跳过表头行
4. 提取 order_id 和 user_id 作为消息 Key（保证同一用户的消息进入同一分区）
5. 原始行作为消息 Value，发送到 topic `order_events`
6. 每发送 10,000 条打印一次进度

**CSV 数据格式：** 分号分隔，至少 20 列。关键字段位置：

| 字段 | 位置 | 说明 |
|------|------|------|
| user_id | parts(0) | 用户 ID |
| create_time | parts(2) | 创建时间 |
| product_id | parts(5) | 商品 ID |
| amount | parts(14) | 金额/成本 |
| order_id | parts(18) | 订单 ID |

### KafkaOrderConsumer

`KafkaOrderConsumer` 使用 Spark Streaming 消费 Kafka 中的订单数据，写入 Hive ODS 表。

**实现逻辑：**
1. 创建 Spark Streaming Context，批次间隔 30 秒
2. 通过 ZooKeeper（`localhost:2181`）连接 Kafka
3. 消费 topic `order_events`，group ID 为 `order_consumer_group`
4. 解析每条消息：按 `;` 分隔，提取 5 个核心字段
   - order_id、user_id、product_id、amount、create_time
5. 对缺失字段使用默认值填充
6. 追加写入 Hive 表 `ods_user_orders_streaming`

**关键配置：**
- 批次间隔：30 秒
- Storage Level：MEMORY_AND_DISK_SER_2（磁盘优先，容错）
- Driver 内存：1g，Executor 内存：512m

## 3.2 离线 ETL 模块（Spark SQL）

### UserProfileETL

`UserProfileETL` 是整个系统的核心 ETL 任务，负责将 ODS 原始数据清洗、转换、聚合，生成用户标签。

**实现流程：**

```
ODS（原始订单数据）
  │
  ├─ 空值填充：金额为空→0.0，时间为空→"1970-01-01 00:00:00"
  ├─ 金额保留两位小数
  ├─ 去重
  └─ 过滤：user_id 非空 且 amount > 0
  │
  ▼
DWD（清洗后明细数据）
  │
  ├─ 按 user_id 分组聚合
  ├─ 统计：订单数、总消费、平均消费、购买商品数
  ├─ 生成标签：
  │   ├─ consume_level（消费等级：高/中/低）
  │   ├─ active_level（活跃等级：高/中/低）
  │   └─ price_level（价格敏感度：高/中/低）
  │
  ▼
DWS（用户标签 + 聚合特征）
  │
  ├─ 写入 MySQL（user_tag 表）— 分批 upsert，每批 5000 条
  └─ 写入 Redis（Hash key: user:tag:{userId}）— Jedis Pipeline，TTL 3600s
```

**标签生成规则：**

| 标签 | 划分依据 | 分类 |
|------|----------|------|
| consume_level | 总消费金额 | 高(>5000) / 中(1000~5000) / 低(<1000) |
| active_level | 订单数量 | 高(>50) / 中(10~50) / 低(<10) |
| price_level | 平均消费金额 | 高(>200) / 中(50~200) / 低(<50) |

**MySQL 写入策略：** 采用分批写入，每批 5000 条，使用 INSERT ... ON DUPLICATE KEY UPDATE 实现 upsert。大概处理了 100 万条数据，分约 200 批写入。

## 3.3 模型训练模块（Spark MLlib）

### UserConsumePredict

`UserConsumePredict` 使用 Spark MLlib 的 SVM 算法对用户消费能力进行二分类预测。

**实现流程：**

```
DWS（用户标签数据）
  │
  ├─ 构造标签：label = 1（若 totalAmount > 500），否则 label = 0
  ├─ 特征向量：[订单数, 总消费, 平均消费, 商品数]
  ├─ 特征归一化
  │
  ▼
训练数据集
  │
  ├─ 数据拆分：70% 训练集 / 30% 测试集
  ├─ SVMWithSGD 训练（100 轮迭代）
  ├─ 模型评估：Accuracy / Precision / Recall / F1 / AUC
  │
  ▼
预测结果
  │
  ├─ 对所有用户生成预测
  ├─ Sigmoid 函数将 SVM 原始输出转换为概率值
  ├─ 写入 MySQL（user_consume_predict 表）— 分批 upsert
  └─ 写入 Redis（Hash key: user:predict:{userId}）— Jedis Pipeline，TTL 3600s
```

**SVM 模型参数：**
- 算法：SVMWithSGD（随机梯度下降）
- 迭代次数：100
- 数据拆分：70% 训练 / 30% 测试
- 正样本阈值：总消费金额 > 500

**评估指标：**
- Accuracy（准确率）
- Precision（精确率）
- Recall（召回率）
- F1 Score
- AUC（ROC 曲线下面积）

**概率转换：** SVM 原始输出是 margin 值，通过 Sigmoid 函数 `σ(x) = 1 / (1 + e^(-x))` 转换为 [0, 1] 区间的概率值，作为 `predictProbability` 存储。

## 3.4 服务接口模块（SpringBoot）

### 架构概览

包名 `com.bigdata.userprofile`，端口 8081：

```
controller/UserProfileController  → REST API 入口
service/UserProfileService        → 业务逻辑（Redis 优先 → MySQL 回查）
entity/UserTag / UserConsumePredict → JPA 实体
repository/UserTagRepository / UserConsumePredictRepository → Spring Data JPA
config/RedisConfig                → StringRedisSerializer，与 Spark Jedis 原始字符串写入保持一致
config/XxlJobConfig               → XXL-Job 执行器注册
job/UserProfileJobHandler         → 3 个定时任务 handler
```

### API 端点

| 方法 | 端点 | 说明 |
|------|------|------|
| GET | `/api/userprofile/tag/{userId}` | 用户标签查询（Redis→MySQL 回查） |
| GET | `/api/userprofile/predict/{userId}` | 消费能力预测查询（Redis→MySQL 回查） |
| GET | `/api/userprofile/tag/id/{id}` | 按主键查询标签 |
| GET | `/api/userprofile/predict/id/{id}` | 按主键查询预测结果 |
| POST | `/api/userprofile/redis/preload/tags` | 预热标签到 Redis |
| POST | `/api/userprofile/redis/preload/predictions` | 预热预测结果到 Redis |
| POST | `/api/userprofile/redis/preload/all` | 全量预热 |

### Redis 一致性

这是本系统的一个关键设计点。Spark ETL 使用 Jedis 以原始字符串写入 Redis Hash，SpringBoot 使用 StringRedisSerializer 读取。两边的数据格式必须保持一致，否则会出现反序列化错误。我在 `RedisConfig` 中统一配置了 StringRedisSerializer，确保 Key 和 Value 都以字符串形式存取。

## 3.5 任务调度模块（XXL-Job）

### Handler 列表

| Handler | 触发方式 | 说明 |
|---------|----------|------|
| `userProfileEtlHandler` | spark-submit | 执行 UserProfileETL，刷新用户标签 |
| `modelRetrainHandler` | spark-submit | 执行 UserConsumePredict，重训练 SVM 模型 |
| `redisPreloadHandler` | Service 调用 | 全量预热 Redis 缓存 |

JobHandler 通过 `Runtime.exec` 执行 spark-submit 命令，配置来自 `application.yml` 的 `spark.submit-path` 和 `spark.etl.jar`。

### 调度策略

- ETL 任务：每日定时执行，更新用户标签
- 模型重训练：定期执行（如每周），用最新数据重训练 SVM 模型
- Redis 预热：ETL 完成后触发，确保缓存与数据库同步

## 3.6 日志监控模块（ELK）

### 架构

```
SpringBoot 应用日志
    │
    ▼
Logstash（采集 + 处理）
    │
    ▼
Elasticsearch（存储 + 索引）
    │
    ▼
Kibana（可视化 + 检索）
```

- **Logstash**：监听 SpringBoot 产生的 JSON 格式日志文件 `/opt/bigdata/logs/userprofile-json.log`，解析后写入 Elasticsearch
- **Elasticsearch**：单节点集群 `bigdata-cluster`，索引名 `userprofile-logs-{YYYY.MM.dd}`
- **Kibana**：中文界面，提供日志搜索、过滤、可视化面板

---

# 四、项目构建与运行

## 4.1 项目结构

```
bigdata-tech-hadoop/
├── spark-etl/                  # Spark ETL 与机器学习（Scala + Maven）
│   └── src/main/scala/com/bigdata/etl/
│       ├── AppConfig.scala           # 集中配置常量
│       ├── KafkaOrderProducer.scala  # Kafka 生产者
│       ├── KafkaOrderConsumer.scala  # Kafka 消费者
│       ├── UserProfileETL.scala      # ETL 主流程
│       └── UserConsumePredict.scala  # SVM 模型训练
├── springboot-userprofile/     # SpringBoot 后端（Java + Maven）
│   └── src/main/java/com/bigdata/userprofile/
│       ├── controller/              # REST API
│       ├── service/                 # 业务逻辑
│       ├── entity/                  # JPA 实体
│       ├── repository/              # 数据访问
│       ├── config/                  # Redis + XXL-Job 配置
│       └── job/                     # 定时任务
├── config/                     # 配置文件（同步到虚拟机）
│   ├── hadoop/ hive/ spark/ kafka/ redis/
├── data/                       # 模拟数据
├── docs/                       # 项目文档
└── sql/                        # SQL 脚本（MySQL + Hive 建表语句）
```

## 4.2 构建命令

```bash
# spark-etl（Scala + Maven Assembly，产出 jar-with-dependencies）
cd spark-etl && mvn clean package -DskipTests
# 产出：target/spark-etl-1.0-SNAPSHOT-jar-with-dependencies

# springboot-userprofile（SpringBoot + Maven）
cd springboot-userprofile && mvn clean package -DskipTests
# 产出：target/userprofile-1.0-SNAPSHOT.jar
```

**关键约束：** Spark 依赖 scope=provided，运行时由 spark-submit 提供；只有 spark-streaming-kafka 和 mysql-connector/jedis 打进 fat jar。

## 4.3 运行命令

按顺序执行数据流水线：

```bash
# 步骤 1：启动 Kafka Producer（先启动）
spark-submit --class com.bigdata.etl.KafkaOrderProducer --master local[*] /opt/bigdata/jars/spark-etl.jar

# 步骤 2：启动 Kafka Consumer（与步骤1同时运行）
spark-submit --class com.bigdata.etl.KafkaOrderConsumer --master local[*] /opt/bigdata/jars/spark-etl.jar

# 步骤 3：执行 ETL（等步骤2完成后再执行）
spark-submit --class com.bigdata.etl.UserProfileETL --master local[*] /opt/bigdata/jars/spark-etl.jar

# 步骤 4：训练模型（等步骤3完成后再执行）
spark-submit --class com.bigdata.etl.UserConsumePredict --master local[*] /opt/bigdata/jars/spark-etl.jar

# 步骤 5：启动 SpringBoot 服务
java -jar /opt/bigdata/jars/userprofile-1.0-SNAPSHOT.jar
```

## 4.4 环境验证

部署完成后，通过 `jps` 命令检查所有 Java 进程：

```
# 应该能看到以下进程
NameNode           # HDFS
DataNode           # HDFS
SecondaryNameNode  # HDFS
ResourceManager    # YARN
NodeManager        # YARN
QuorumPeerMain     # ZooKeeper（Kafka 自带）
Kafka              # Kafka
Elasticsearch      # ES
```

Web UI 验证：

| 服务 | 地址 |
|------|------|
| HDFS Web UI | http://虚拟机IP:50070 |
| YARN Web UI | http://虚拟机IP:8088 |
| Elasticsearch | http://虚拟机IP:9200 |
| Kibana | http://虚拟机IP:5601 |
| XXL-Job Admin | http://虚拟机IP:8080/xxl-job-admin |
| SpringBoot API | http://虚拟机IP:8081 |

---

# 五、数据处理详解

## 5.1 数据规模

我们大概处理了 100 万条订单数据，来源于 5 个 CSV 文件。数据以分号分隔，每条记录至少 20 列。

## 5.2 数据流转过程

```
CSV 文件（本地）
    │  KafkaOrderProducer（逐行读取）
    ▼
Kafka Topic "order_events"
    │  KafkaOrderConsumer（Spark Streaming，30s 批次）
    ▼
Hive ODS 表 ods_user_orders_streaming
    │  UserProfileETL（Spark SQL）
    ├─ 清洗 → DWD
    └─ 聚合 → DWS
    │
    ├─→ MySQL（user_tag 表）— 分批 upsert，每批 5000 条
    └─→ Redis（user:tag:{userId}）— Jedis Pipeline
    │  UserConsumePredict（Spark MLlib）
    ▼
SVM 预测结果
    ├─→ MySQL（user_consume_predict 表）
    └─→ Redis（user:predict:{userId}）
```

## 5.3 写入策略

写入 MySQL 时采用分批写入，每次写入 5000+ 条，大概分 200 批。使用 `INSERT ... ON DUPLICATE KEY UPDATE` 实现 upsert 语义，确保重复执行不会产生重复数据。

写入 Redis 时使用 Jedis Pipeline 批量提交，减少网络往返开销，同时设置 3600 秒 TTL。

---

# 六、踩坑总结

在开发过程中，我遇到了不少问题，总结如下：

## 6.1 环境问题

| 问题 | 原因 | 解决方案 |
|------|------|----------|
| wget 下载 403 | 镜像站防爬虫 | wget 加 UA 参数 |
| MySQL 初始化失败 | SELinux 阻止 | 临时关闭 SELinux |
| Web UI 无法访问 | 防火墙未关闭 | `systemctl stop firewalld` |
| YARN Web UI 无法访问 | 默认绑定 127.0.0.1 | 改为 0.0.0.0:8088 |
| ES 启动失败 | root 用户启动 | 切换到 hadoop 用户 |
| ES 启动失败 | vm.max_map_count 太小 | 设置为 262144 |

## 6.2 组件兼容问题

| 问题 | 原因 | 解决方案 |
|------|------|----------|
| Hive CLI 启动报错 | jline 版本冲突 | 替换 Hadoop 的 jline-0.9.94.jar 为 Hive 的 jline-2.12.jar |
| Hive 元数据初始化失败 | ${system:java.io.tmpdir} 未解析 | hive-site.xml 中显式配置路径 |
| Hive 连接 MySQL 失败 | MySQL 用户权限 | 创建 'hive'@'localhost' 和 'hive'@'%' |
| Redis 编译失败 | CentOS 7 glibc 版本 | `make MALLOC=libc` |
| Spark 依赖冲突 | Spark 依赖 scope 未设 provided | pom.xml 中设 scope=provided |

## 6.3 数据一致性问题

| 问题 | 原因 | 解决方案 |
|------|------|----------|
| SpringBoot 读 Redis 乱码 | 序列化方式不一致 | RedisConfig 统一使用 StringRedisSerializer |
| 重复执行 ETL 产生重复数据 | INSERT 无去重 | 使用 ON DUPLICATE KEY UPDATE |
| Redis 缓存过期后查询变慢 | TTL 到期 | 定时预热（XXL-Job redisPreloadHandler） |

---

# 七、总结与收获

本项目从零开始，在单机 CentOS 7.9 虚拟机上完成了 13 个大数据组件的部署与集成，实现了从数据采集到服务暴露的完整用户画像系统。

**技术收获：**
- 掌握了大数据组件的部署与配置，理解了各组件间的依赖关系
- 实践了 Hive 三层数仓建模（ODS → DWD → DWS）
- 使用 Spark SQL 完成离线 ETL，Spark MLlib 完成模型训练
- 实现了 MySQL + Redis 双存储架构与缓存回查策略
- 使用 SpringBoot 暴露 RESTful API，XXL-Job 实现任务调度

**踩坑收获：**
- 版本兼容性是大数据项目最大的坑，老版本组件的下载和依赖冲突需要耐心排查
- 环境问题（SELinux、防火墙、用户权限）往往是部署阶段最耗时的问题
- 数据一致性（Redis 序列化、upsert 语义、缓存预热）是系统稳定运行的关键

**不足与改进：**
- 单机部署限制了系统的扩展性，生产环境应采用集群部署
- SVM 模型较简单，可尝试更复杂的算法（随机森林、XGBoost 等）
- 缺少实时流处理环节，可引入 Spark Structured Streaming 或 Flink
- 缺少完善的监控告警体系，可引入 Prometheus + Grafana
