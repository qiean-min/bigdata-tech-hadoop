# 大数据用户画像系统 - 常用命令手册

> 运行用户：hadoop（除非特别标注 sudo/nvwang）
> 虚拟机 IP：192.168.242.129

---

## 一、服务启动（按顺序）

> **启动顺序很重要**：HDFS → YARN → MySQL → Hive → Kafka → Redis → Elasticsearch → Logstash → Kibana → XXL-Job → SpringBoot

### 第1步：Hadoop（HDFS + YARN）

```bash
start-dfs.sh
start-yarn.sh

# 验证
jps
# 应看到：NameNode、DataNode、SecondaryNameNode、ResourceManager、NodeManager
```

### 第2步：MySQL

```bash
# MySQL 以 mysql 用户运行，hadoop 用户通过 sudo 操作
systemctl start service mysql

# 验证
sudo systemctl status mysql
mysql -u root -p'root123' -e "SELECT 1"
```

### 第3步：Hive Metastore

```bash
# 后台启动 metastore 服务（Spark SQL 访问 Hive 表依赖此服务）
nohup hive --service metastore > /opt/bigdata/logs/hive/metastore.log 2>&1 &

# 验证
jps | grep RunJar
netstat -tlnp | grep 9083
```

### 第4步：Kafka（含内置 ZooKeeper）

```bash
# 先启动 ZooKeeper
nohup zookeeper-server-start.sh $KAFKA_HOME/config/zookeeper.properties > /opt/bigdata/logs/kafka/zookeeper.log 2>&1 &
sleep 5

# 再启动 Kafka Broker
nohup kafka-server-start.sh $KAFKA_HOME/config/server.properties > /opt/bigdata/logs/kafka/kafka.log 2>&1 &
sleep 5

# 验证
jps | grep Kafka
netstat -tlnp | grep 9092

# 创建 topic（仅首次需要）
kafka-topics.sh --create --zookeeper localhost:2181 --replication-factor 1 --partitions 1 --topic order_events

# 验证 topic
kafka-topics.sh --list --zookeeper localhost:2181
```

### 第5步：Redis

```bash
redis-server /opt/bigdata/services/redis/redis.conf

# 验证
redis-cli -a redis123 ping
# 应返回 PONG
```

### 第6步：Elasticsearch

```bash
# 后台启动（不能用 root 启动）
elasticsearch -d

# 验证
curl http://localhost:9200
# 应返回 JSON，包含 "You Know, for Search"
```

### 第7步：Logstash

```bash
nohup logstash -f /opt/bigdata/services/logstash/config/logstash-userprofile.conf > /opt/bigdata/logs/logstash/logstash.log 2>&1 &

# 验证
netstat -tlnp | grep 9600
```

### 第8步：Kibana

```bash
nohup kibana > /opt/bigdata/logs/kibana/kibana.log 2>&1 &

# 验证
netstat -tlnp | grep 5601

# 浏览器访问：http://192.168.242.129:5601
```

### 第9步：XXL-Job Admin

```bash
nohup java -jar /opt/bigdata/services/xxl-job/xxl-job-admin-2.3.1.jar > /opt/bigdata/logs/xxl-job/xxl-job-admin.log 2>&1 &

# 验证
netstat -tlnp | grep 8080

# 浏览器访问：http://192.168.242.129:8080/xxl-job-admin
# 账号：admin / 123456
```

### 第10步：SpringBoot 用户画像服务

```bash
nohup java -jar /opt/bigdata/jars/userprofile-1.0-SNAPSHOT.jar > /opt/bigdata/logs/userprofile/userprofile.log 2>&1 &

# 验证
netstat -tlnp | grep 8081
curl http://localhost:8081/api/userprofile/tag/1
```

---

## 二、服务停止（按逆序）

```bash
# 10. SpringBoot
kill $(ps -ef | grep userprofile-1.0-SNAPSHOT | grep -v grep | awk '{print $2}')

# 9. XXL-Job Admin
kill $(ps -ef | grep xxl-job-admin | grep -v grep | awk '{print $2}')

# 8. Kibana
kill $(ps -ef | grep kibana | grep -v grep | awk '{print $2}')

# 7. Logstash
kill $(ps -ef | grep logstash | grep -v grep | awk '{print $2}')

# 6. Elasticsearch
kill $(ps -ef | grep elasticsearch | grep -v grep | awk '{print $2}')

# 5. Redis
redis-cli -a redis123 shutdown

# 4. Kafka
kafka-server-stop.sh
# ZooKeeper
zookeeper-server-stop.sh

# 3. Hive Metastore
kill $(ps -ef | grep metastore | grep -v grep | awk '{print $2}')

# 2. MySQL
sudo systemctl stop mysql

# 1. Hadoop
stop-yarn.sh
stop-dfs.sh
```

---

## 三、一键启动脚本

```bash
# 创建脚本
cat > /opt/bigdata/scripts/start-all.sh << 'EOF'
#!/bin/bash
echo "===== 启动大数据用户画像系统 ====="

echo "[1/10] 启动 Hadoop..."
start-dfs.sh
start-yarn.sh
sleep 5

echo "[2/10] 启动 MySQL..."
sudo systemctl start mysqld
sleep 3

echo "[3/10] 启动 Hive Metastore..."
mkdir -p /opt/bigdata/logs/hive
nohup hive --service metastore > /opt/bigdata/logs/hive/metastore.log 2>&1 &
sleep 10

echo "[4/10] 启动 ZooKeeper + Kafka..."
nohup zookeeper-server-start.sh $KAFKA_HOME/config/zookeeper.properties > /opt/bigdata/logs/kafka/zookeeper.log 2>&1 &
sleep 5
nohup kafka-server-start.sh $KAFKA_HOME/config/server.properties > /opt/bigdata/logs/kafka/kafka.log 2>&1 &
sleep 5

echo "[5/10] 启动 Redis..."
redis-server /opt/bigdata/services/redis/redis.conf
sleep 2

echo "[6/10] 启动 Elasticsearch..."
elasticsearch -d
sleep 10

echo "[7/10] 启动 Logstash..."
mkdir -p /opt/bigdata/logs/logstash
nohup logstash -f /opt/bigdata/services/logstash/config/logstash-userprofile.conf > /opt/bigdata/logs/logstash/logstash.log 2>&1 &
sleep 10

echo "[8/10] 启动 Kibana..."
mkdir -p /opt/bigdata/logs/kibana
nohup kibana > /opt/bigdata/logs/kibana/kibana.log 2>&1 &
sleep 5

echo "[9/10] 启动 XXL-Job Admin..."
mkdir -p /opt/bigdata/logs/xxl-job
nohup java -jar /opt/bigdata/services/xxl-job/xxl-job-admin-2.3.1.jar > /opt/bigdata/logs/xxl-job/xxl-job-admin.log 2>&1 &
sleep 10

echo "[10/10] 启动 SpringBoot 用户画像服务..."
mkdir -p /opt/bigdata/logs/userprofile
nohup java -jar /opt/bigdata/jars/userprofile-1.0-SNAPSHOT.jar > /opt/bigdata/logs/userprofile/userprofile.log 2>&1 &
sleep 5

echo ""
echo "===== 启动完成，检查服务状态 ====="
echo "Hadoop:    $(jps | grep -c NameNode) 个 HDFS 进程"
echo "MySQL:     $(sudo systemctl is-active mysqld)"
echo "Hive:      $(jps | grep -c RunJar) 个 Hive 进程"
echo "Kafka:     $(jps | grep -c Kafka)"
echo "Redis:     $(redis-cli -a redis123 ping 2>/dev/null)"
echo "ES:        $(curl -s http://localhost:9200 2>/dev/null | grep -c 'You Know')"
echo "Kibana:    http://192.168.242.129:5601"
echo "XXL-Job:   http://192.168.242.129:8080/xxl-job-admin"
echo "用户画像:  http://192.168.242.129:8081"
EOF

chmod +x /opt/bigdata/scripts/start-all.sh
```

```bash
# 创建停止脚本
cat > /opt/bigdata/scripts/stop-all.sh << 'EOF'
#!/bin/bash
echo "===== 停止大数据用户画像系统 ====="

echo "[1] 停止 SpringBoot..."
kill $(ps -ef | grep userprofile-1.0-SNAPSHOT | grep -v grep | awk '{print $2}') 2>/dev/null

echo "[2] 停止 XXL-Job Admin..."
kill $(ps -ef | grep xxl-job-admin | grep -v grep | awk '{print $2}') 2>/dev/null

echo "[3] 停止 Kibana..."
kill $(ps -ef | grep kibana | grep -v grep | awk '{print $2}') 2>/dev/null

echo "[4] 停止 Logstash..."
kill $(ps -ef | grep logstash | grep -v grep | awk '{print $2}') 2>/dev/null

echo "[5] 停止 Elasticsearch..."
kill $(ps -ef | grep elasticsearch | grep -v grep | awk '{print $2}') 2>/dev/null
sleep 3

echo "[6] 停止 Redis..."
redis-cli -a redis123 shutdown 2>/dev/null

echo "[7] 停止 Kafka..."
kafka-server-stop.sh 2>/dev/null
sleep 3
echo "[7] 停止 ZooKeeper..."
zookeeper-server-stop.sh 2>/dev/null
sleep 3

echo "[8] 停止 Hive Metastore..."
kill $(ps -ef | grep metastore | grep -v grep | awk '{print $2}') 2>/dev/null

echo "[9] 停止 MySQL..."
sudo systemctl stop mysqld

echo "[10] 停止 Hadoop..."
stop-yarn.sh
stop-dfs.sh

echo "===== 全部服务已停止 ====="
EOF

chmod +x /opt/bigdata/scripts/stop-all.sh
```

---

## 四、项目编译与部署

### 4.1 从 Windows 上传源码到虚拟机

```powershell
# Windows PowerShell 中执行
cd d:\bigdata-project\bigdata-tech-hadoop

# 上传 spark-etl
scp -r spark-etl nvwang@192.168.242.129:~

# 上传 springboot-userprofile
scp -r springboot-userprofile nvwang@192.168.242.129:~
```

### 4.2 在虚拟机中编译

```bash
# 移动源码到 bigdata 目录
sudo rm -rf /opt/bigdata/spark-etl
sudo mv ~/spark-etl /opt/bigdata/
sudo chown -R hadoop:hadoop /opt/bigdata/spark-etl

# 编译 spark-etl
su - hadoop
cd /opt/bigdata/spark-etl
mvn clean package -DskipTests

# 复制 jar 包
cp target/spark-etl-1.0-SNAPSHOT-jar-with-dependencies.jar /opt/bigdata/jars/spark-etl.jar

# 编译 springboot-userprofile
sudo rm -rf /opt/bigdata/springboot-userprofile
sudo mv ~/springboot-userprofile /opt/bigdata/
sudo chown -R hadoop:hadoop /opt/bigdata/springboot-userprofile

cd /opt/bigdata/springboot-userprofile
mvn clean package -DskipTests

cp target/userprofile-1.0-SNAPSHOT.jar /opt/bigdata/jars/userprofile-1.0-SNAPSHOT.jar
```

---

## 五、数据流程执行命令

> 以下命令按顺序执行，完成完整数据流水线

### 5.1 启动 Kafka 消费者（持续运行）

```bash
spark-submit --class com.bigdata.etl.KafkaOrderConsumer --master local[*] /opt/bigdata/jars/spark-etl.jar
```

### 5.2 启动 Kafka 生产者（发送数据）

```bash
# 新开一个终端
spark-submit --class com.bigdata.etl.KafkaOrderProducer --master local[*] /opt/bigdata/jars/spark-etl.jar
```

### 5.3 运行 ETL（Hive 三层 + 特征工程 + MySQL + Redis）

```bash
spark-submit --class com.bigdata.etl.UserProfileETL --master local[*] /opt/bigdata/jars/spark-etl.jar
```

### 5.4 运行 SVM 模型训练

```bash
spark-submit --class com.bigdata.etl.UserConsumePredict --master local[*] /opt/bigdata/jars/spark-etl.jar
```

### 5.5 验证 API

```bash
# 查询用户标签
curl http://192.168.242.129:8081/api/userprofile/tag/{user_id}

# 查询消费预测
curl http://192.168.242.129:8081/api/userprofile/predict/{user_id}

# Redis 预热
curl -X POST http://192.168.242.129:8081/api/userprofile/redis/preload/all
```

---

## 六、常用验证命令

```bash
# 查看所有 Java 进程
jps

# 查看 MySQL 数据
mysql -u root -p'root123' -e "USE userprofile; SELECT COUNT(*) FROM user_tag; SELECT COUNT(*) FROM user_consume_predict;"

# 查看 Redis 数据
redis-cli -a redis123
> keys user:tag:*
> keys user:predict:*
> hgetall user:tag:某个user_id
> exit

# 查看 Hive 表
hive -e "USE userprofile; SHOW TABLES; SELECT COUNT(*) FROM dws_user_tags;"

# 查看 Kafka Topic
kafka-topics.sh --describe --zookeeper localhost:2181 --topic order_events

# 查看 HDFS
hdfs dfs -ls /user/hive/warehouse/userprofile.db/
```
