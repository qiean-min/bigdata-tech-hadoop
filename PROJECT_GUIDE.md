# 大数据用户画像项目完整指南

## 项目结构

```
bigdata-tech-hadoop/
├── springboot-userprofile/   # SpringBoot 服务（API + XXL-Job执行器）
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/bigdata/userprofile/
│       │   ├── UserprofileApplication.java
│       │   ├── config/XxlJobConfig.java
│       │   ├── entity/UserTag.java
│       │   ├── entity/UserConsumePredict.java
│       │   ├── repository/UserTagRepository.java
│       │   ├── repository/UserConsumePredictRepository.java
│       │   ├── service/UserProfileService.java
│       │   ├── controller/UserProfileController.java
│       │   └── job/UserProfileJobHandler.java
│       └── resources/application.yml
├── spark-etl/                # Spark ETL + 机器学习
│   ├── pom.xml
│   └── src/main/scala/com/bigdata/etl/
│       ├── KafkaOrderProducer.scala
│       ├── KafkaOrderConsumer.scala
│       ├── UserProfileETL.scala
│       └── UserConsumePredict.scala
├── sql/                      # SQL脚本
│   └── mysql/init_tables.sql
├── docs/                     # 部署文档
└── data/                     # 数据文件
```

## 完整使用步骤

### 第一步：上传项目代码到虚拟机

在 Windows 上执行以下命令：

```powershell
# 进入项目根目录
cd d:\bigdata-project\bigdata-tech-hadoop

# 递归上传整个项目到虚拟机
scp -r springboot-userprofile spark-etl sql nvwang@192.168.242.129:/opt/bigdata/

# 在虚拟机上修改所有者
ssh nvwang@192.168.242.129 "sudo chown -R hadoop:hadoop /opt/bigdata"
```

### 第二步：初始化 MySQL 数据库

在虚拟机上执行：

```bash
# 切换到 hadoop 用户
su - hadoop

# 执行初始化脚本
mysql -u root -p < /opt/bigdata/sql/mysql/init_tables.sql
# 输入密码：root123
```

### 第三步：编译项目

#### 编译 Spark ETL 项目：

```bash
cd /opt/bigdata/spark-etl
mvn clean package -DskipTests

# 复制 jar 包到统一位置
mkdir -p /opt/bigdata/jars
cp target/spark-etl-1.0-SNAPSHOT-jar-with-dependencies.jar /opt/bigdata/jars/spark-etl.jar
```

#### 编译 SpringBoot 项目：

```bash
cd /opt/bigdata/springboot-userprofile
mvn clean package -DskipTests

# 复制 jar 包到统一位置
cp target/userprofile-1.0-SNAPSHOT.jar /opt/bigdata/jars/
```

### 第四步：启动 SpringBoot 服务

```bash
cd /opt/bigdata/jars
nohup java -jar userprofile-1.0-SNAPSHOT.jar > /opt/bigdata/logs/userprofile.log 2>&1 &

# 查看日志
tail -f /opt/bigdata/logs/userprofile.log
```

### 第五步：配置 XXL-Job 任务

1. 访问 XXL-Job Admin: http://192.168.242.129:8080/xxl-job-admin
2. 登录: admin / 123456
3. 执行器管理 -> 新增:
   - AppName: userprofile-executor
   - 名称: 用户画像执行器
   - 注册方式: 自动注册
4. 任务管理 -> 新增:
   - 执行器: 用户画像执行器
   - 任务描述: 每日用户标签更新ETL任务
   - Cron: 0 0 2 * * ?
   - JobHandler: userProfileEtlHandler

### 第六步：运行 Spark ETL 任务（首次手动运行）

```bash
cd /opt/bigdata/services/spark
bin/spark-submit \
    --class com.bigdata.etl.UserProfileETL \
    --master local[2] \
    /opt/bigdata/jars/spark-etl.jar
```

### 第七步：运行 SVM 模型训练任务

```bash
cd /opt/bigdata/services/spark
bin/spark-submit \
    --class com.bigdata.etl.UserConsumePredict \
    --master local[2] \
    /opt/bigdata/jars/spark-etl.jar
```

### 第八步：测试 API 接口

```bash
# 查询用户标签
curl http://192.168.242.129:8081/api/userprofile/tag/user_1

# 查询消费能力预测
curl http://192.168.242.129:8081/api/userprofile/predict/user_1
```

### 第九步：测试 Kafka 数据采集

```bash
# 先创建 topic
cd /opt/bigdata/services/kafka
bin/kafka-topics.sh --create --zookeeper localhost:2181 --replication-factor 1 --partitions 1 --topic user_orders

# 运行生产者（新终端）
cd /opt/bigdata/services/spark
bin/spark-submit \
    --class com.bigdata.etl.KafkaOrderProducer \
    --master local[2] \
    /opt/bigdata/jars/spark-etl.jar

# 运行消费者（另一个终端）
cd /opt/bigdata/services/spark
bin/spark-submit \
    --class com.bigdata.etl.KafkaOrderConsumer \
    --master local[2] \
    /opt/bigdata/jars/spark-etl.jar
```

## 各模块说明

### 1. 数据采集模块
- KafkaOrderProducer: 模拟用户订单数据，发送到 Kafka
- KafkaOrderConsumer: Spark Streaming 消费 Kafka 数据

### 2. 离线 ETL 与数仓模块
- ODS层: 原始数据层
- DWD层: 清洗去重后的明细层
- DWS层: 汇总后的用户标签层

### 3. SVM 模型模块
- 特征构造: 订单数量、总金额、平均金额、最近登录天数
- 模型训练: Spark MLlib SVM 二分类
- 模型评估: 输出准确率、精确率、召回率

### 4. 结果存储模块
- MySQL: 存储用户标签和预测结果
- Redis: 缓存热点用户数据（1小时过期）

### 5. 服务接口模块
- /api/userprofile/tag/{userId}: 查询用户标签
- /api/userprofile/predict/{userId}: 查询消费能力预测

### 6. 任务调度模块
- XXL-Job: 定时执行 ETL 和模型重训练

## 常见问题

### 1. 路径配置问题
代码中所有路径都是 CentOS 路径，在 Windows 开发时不需要修改，直接上传到 CentOS 编译运行即可。

### 2. MySQL 连接问题
确保 MySQL 服务已启动，用户名密码正确，防火墙已关闭。

### 3. 内存问题
如果 Spark 运行时内存不足，可以在 spark-submit 时添加参数：
```bash
--executor-memory 2g --driver-memory 2g
```

## 快速验证清单

- [ ] MySQL 表已创建
- [ ] Spark ETL 执行成功
- [ ] 模型训练完成，输出评估指标
- [ ] MySQL 中已有用户标签数据
- [ ] SpringBoot 服务已启动
- [ ] API 接口可以正常访问
- [ ] XXL-Job 执行器已注册
- [ ] XXL-Job 任务可以正常执行
- [ ] Kafka 数据可以正常生产和消费
