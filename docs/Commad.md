```powershell
cd d:\bigdata-project\bigdata-tech-hadoop
scp -r spark-etl nvwang@192.168.242.129:~
```
```bash
sudo rm -rf /opt/bigdata/spark-etl
sudo mv ~/spark-etl /opt/bigdata/
sudo chown -R hadoop:hadoop /opt/bigdata/spark-etl
```

```bash
su - hadoop
cd /opt/bigdata/spark-etl
mvn clean package -DskipTests
cp target/spark-etl-1.0-SNAPSHOT-jar-with-dependencies.jar /opt/bigdata/jars/spark-etl.jar
```
```bash
# ========== 启动消费者 ==========
spark-submit --class com.bigdata.etl.KafkaOrderConsumer --master local[2] /opt/bigdata/jars/spark-etl.jar
```

```bash
spark-submit --class com.bigdata.etl.KafkaOrderProducer --master local[2] /opt/bigdata/jars/spark-etl.jar
```
# 2. 运行 ETL（读取 CSV、Hive 三层、特征工程、MySQL）

```bash
spark-submit --class com.bigdata.etl.UserProfileETL --master local[2] /opt/bigdata/jars/spark-etl.jar
```
# 3. 运行 SVM 模型训练

```bash
spark-submit --class com.bigdata.etl.UserConsumePredict --master local[2] /opt/bigdata/jars/spark-etl.jar
```
# 4. 测试 API
```bash
curl http://192.168.242.129:8081/api/userprofile/tag/[user_id]
```
