# CentOS 7.9 虚拟机环境部署指南

## 环境说明
- 操作系统：CentOS 7.9.2009
- 默认用户：nvwang（有sudo权限）
- 软件包目录：/opt/bigdata/software/
- 运行用户：hadoop（需新建）

## 部署步骤总览
1. 创建hadoop用户并配置权限
2. 配置系统环境和必要依赖
3. 部署JDK8
4. 部署Hadoop 2.6.5（伪分布式）
5. 部署MySQL 5.7
6. 部署Hive 1.1.1
7. 部署Spark 1.6.3
8. 部署Kafka
9. 部署Redis 6.2.14
10. 部署Elasticsearch 6.8.23
11. 部署Kibana 6.8.23
12. 部署XXL-Job

---

## 步骤1：创建hadoop用户

```bash
# 在nvwang用户下执行
sudo useradd hadoop
sudo passwd hadoop
# 设置密码，建议：hadoop123

# 配置sudo权限
sudo echo "hadoop ALL=(ALL) NOPASSWD:ALL" | sudo tee -a /etc/sudoers

# 创建软件安装目录
sudo mkdir -p /opt/bigdata/install
sudo chown -R hadoop:hadoop /opt/bigdata

# 切换到hadoop用户
su - hadoop
```

## 步骤2：系统环境配置

```bash
# 在hadoop用户下执行

# 安装必要依赖
sudo yum install -y gcc gcc-c++ make cmake autoconf automake libtool
sudo yum install -y wget curl net-tools vim lrzsz unzip zip
sudo yum install -y libaio libaio-devel numactl numactl-devel

# 关闭防火墙（开发环境）
sudo systemctl stop firewalld
sudo systemctl disable firewalld

# 关闭SELinux
sudo setenforce 0
sudo sed -i 's/SELINUX=enforcing/SELINUX=disabled/g' /etc/selinux/config

# 配置hosts（获取本机IP后配置）
echo "127.0.0.1   localhost localhost.localdomain" | sudo tee -a /etc/hosts
# 查看本机IP：ip addr

# 配置系统限制
sudo echo "* soft nofile 65536" | sudo tee -a /etc/security/limits.conf
sudo echo "* hard nofile 65536" | sudo tee -a /etc/security/limits.conf
sudo echo "* soft nproc 65536" | sudo tee -a /etc/security/limits.conf
sudo echo "* hard nproc 65536" | sudo tee -a /etc/security/limits.conf
```

## 步骤3：部署JDK8

```bash
# 解压JDK
cd /opt/bigdata/software
tar -zxvf OpenJDK8U-jdk_x64_linux_hotspot_8u482b08.tar.gz -C /opt/bigdata/install/

# 重命名
cd /opt/bigdata/install
mv jdk8u482-b08 jdk8

# 配置环境变量
vim ~/.bashrc

# 添加以下内容：
export JAVA_HOME=/opt/bigdata/install/jdk8
export JRE_HOME=$JAVA_HOME/jre
export CLASSPATH=.:$JAVA_HOME/lib/dt.jar:$JAVA_HOME/lib/tools.jar:$JRE_HOME/lib
export PATH=$PATH:$JAVA_HOME/bin:$JRE_HOME/bin

# 使配置生效
source ~/.bashrc

# 验证
java -version
# 应该显示openjdk version "1.8.0_482"
```

## 步骤4：部署Hadoop 2.6.5（伪分布式）

```bash
# 解压
cd /opt/bigdata/software
tar -zxvf hadoop-2.6.5.tar.gz -C /opt/bigdata/install/

# 配置环境变量
vim ~/.bashrc

# 添加：
export HADOOP_HOME=/opt/bigdata/install/hadoop-2.6.5
export HADOOP_CONF_DIR=$HADOOP_HOME/etc/hadoop
export PATH=$PATH:$HADOOP_HOME/bin:$HADOOP_HOME/sbin

# 生效
source ~/.bashrc

# 创建数据目录
mkdir -p /opt/bigdata/install/hadoop-2.6.5/data/namenode
mkdir -p /opt/bigdata/install/hadoop-2.6.5/data/datanode
mkdir -p /opt/bigdata/install/hadoop-2.6.5/tmp

# 配置hadoop-env.sh
vim $HADOOP_CONF_DIR/hadoop-env.sh
# 修改JAVA_HOME：
export JAVA_HOME=/opt/bigdata/install/jdk8

# 配置core-site.xml
vim $HADOOP_CONF_DIR/core-site.xml
# 在<configuration>内添加：
<property>
  <name>fs.defaultFS</name>
  <value>hdfs://localhost:9000</value>
</property>
<property>
  <name>hadoop.tmp.dir</name>
  <value>/opt/bigdata/install/hadoop-2.6.5/tmp</value>
</property>

# 配置hdfs-site.xml
vim $HADOOP_CONF_DIR/hdfs-site.xml
# 添加：
<property>
  <name>dfs.replication</name>
  <value>1</value>
</property>
<property>
  <name>dfs.namenode.name.dir</name>
  <value>/opt/bigdata/install/hadoop-2.6.5/data/namenode</value>
</property>
<property>
  <name>dfs.datanode.data.dir</name>
  <value>/opt/bigdata/install/hadoop-2.6.5/data/datanode</value>
</property>

# 配置mapred-site.xml
cp $HADOOP_CONF_DIR/mapred-site.xml.template $HADOOP_CONF_DIR/mapred-site.xml
vim $HADOOP_CONF_DIR/mapred-site.xml
# 添加：
<property>
  <name>mapreduce.framework.name</name>
  <value>yarn</value>
</property>

# 配置yarn-site.xml
vim $HADOOP_CONF_DIR/yarn-site.xml
# 添加：
<property>
  <name>yarn.nodemanager.aux-services</name>
  <value>mapreduce_shuffle</value>
</property>
<property>
  <name>yarn.resourcemanager.hostname</name>
  <value>localhost</value>
</property>

# 配置免密登录
ssh-keygen -t rsa -P '' -f ~/.ssh/id_rsa
cat ~/.ssh/id_rsa.pub >> ~/.ssh/authorized_keys
chmod 600 ~/.ssh/authorized_keys

# 测试免密登录
ssh localhost
# 不需要输入密码表示成功，exit退出

# 格式化NameNode
hdfs namenode -format

# 启动HDFS
start-dfs.sh

# 启动YARN
start-yarn.sh

# 验证
jps
# 应该看到：NameNode, DataNode, SecondaryNameNode, ResourceManager, NodeManager

# 验证Web UI
# HDFS: http://localhost:50070
# YARN: http://localhost:8088
```

## 步骤5：部署MySQL 5.7

```bash
# 卸载mariadb
sudo yum remove -y mariadb-libs

# 解压MySQL
cd /opt/bigdata/software
tar -zxvf mysql-5.7.33-linux-glibc2.12-x86_64.tar.gz -C /opt/bigdata/install/
cd /opt/bigdata/install
mv mysql-5.7.33-linux-glibc2.12-x86_64 mysql-5.7

# 创建mysql用户
sudo useradd -M -s /sbin/nologin mysql

# 创建数据目录
sudo mkdir -p /opt/bigdata/install/mysql-5.7/data
sudo chown -R mysql:mysql /opt/bigdata/install/mysql-5.7

# 初始化MySQL
cd /opt/bigdata/install/mysql-5.7
./bin/mysqld --initialize --user=mysql --basedir=/opt/bigdata/install/mysql-5.7 --datadir=/opt/bigdata/install/mysql-5.7/data

# 记录临时密码！初始化完成后，日志末尾会显示临时密码，类似：A temporary password is generated for root@localhost: xxxxxxxx

# 创建配置文件
sudo vim /etc/my.cnf

# 内容：
[mysqld]
basedir=/opt/bigdata/install/mysql-5.7
datadir=/opt/bigdata/install/mysql-5.7/data
port=3306
socket=/tmp/mysql.sock
character-set-server=utf8mb4
default-storage-engine=INNODB
max_connections=200
[mysql]
socket=/tmp/mysql.sock
[client]
socket=/tmp/mysql.sock

# 配置服务
sudo cp support-files/mysql.server /etc/init.d/mysql
sudo chmod +x /etc/init.d/mysql

# 启动MySQL
sudo service mysql start

# 配置环境变量
echo 'export MYSQL_HOME=/opt/bigdata/install/mysql-5.7' >> ~/.bashrc
echo 'export PATH=$PATH:$MYSQL_HOME/bin' >> ~/.bashrc
source ~/.bashrc

# 登录MySQL修改密码
mysql -uroot -p
# 输入临时密码

# 在MySQL命令行执行：
ALTER USER 'root'@'localhost' IDENTIFIED BY 'root123';
CREATE USER 'root'@'%' IDENTIFIED BY 'root123';
GRANT ALL PRIVILEGES ON *.* TO 'root'@'%' WITH GRANT OPTION;
FLUSH PRIVILEGES;

# 创建Hive数据库
CREATE DATABASE hive DEFAULT CHARSET utf8mb4;
CREATE USER 'hive'@'%' IDENTIFIED BY 'hive123';
GRANT ALL PRIVILEGES ON hive.* TO 'hive'@'%';
FLUSH PRIVILEGES;
exit;
```

## 步骤6：部署Hive 1.1.1

```bash
# 解压
cd /opt/bigdata/software
tar -zxvf apache-hive-1.1.1-bin.tar.gz -C /opt/bigdata/install/
cd /opt/bigdata/install
mv apache-hive-1.1.1-bin hive-1.1.1

# 下载MySQL JDBC驱动
cd /opt/bigdata/software
wget https://repo1.maven.org/maven2/mysql/mysql-connector-java/5.1.49/mysql-connector-java-5.1.49.jar

# 复制驱动到hive lib目录
cp mysql-connector-java-5.1.49.jar /opt/bigdata/install/hive-1.1.1/lib/

# 配置环境变量
echo 'export HIVE_HOME=/opt/bigdata/install/hive-1.1.1' >> ~/.bashrc
echo 'export PATH=$PATH:$HIVE_HOME/bin' >> ~/.bashrc
source ~/.bashrc

# 配置hive-env.sh
cd $HIVE_HOME/conf
cp hive-env.sh.template hive-env.sh
vim hive-env.sh

# 添加：
export HADOOP_HOME=/opt/bigdata/install/hadoop-2.6.5
export HIVE_CONF_DIR=$HIVE_HOME/conf
export HIVE_AUX_JARS_PATH=$HIVE_HOME/lib

# 配置hive-site.xml
cp hive-default.xml.template hive-site.xml
vim hive-site.xml

# 替换以下配置项的值（可以先删除，后添加）：
# 找到javax.jdo.option.ConnectionURL，修改为：
jdbc:mysql://localhost:3306/hive?createDatabaseIfNotExist=true&amp;useSSL=false&amp;characterEncoding=utf8

# 找到javax.jdo.option.ConnectionDriverName，修改为：
com.mysql.jdbc.Driver

# 找到javax.jdo.option.ConnectionUserName，修改为：
hive

# 找到javax.jdo.option.ConnectionPassword，修改为：
hive123

# 找到hive.metastore.warehouse.dir，修改为：
/opt/bigdata/install/hive-1.1.1/warehouse

# 找到hive.exec.scratchdir，修改为：
/opt/bigdata/install/hive-1.1.1/tmp

# 创建HDFS目录
hdfs dfs -mkdir -p /tmp
hdfs dfs -mkdir -p /user/hive/warehouse
hdfs dfs -chmod g+w /tmp
hdfs dfs -chmod g+w /user/hive/warehouse

# 初始化Hive元数据库（需要先在MySQL中创建hive数据库）
schematool -dbType mysql -initSchema

# 启动Hive CLI测试
hive
# 执行：show databases; 应该能看到default数据库
```

## 步骤7：部署Spark 1.6.3

```bash
# 解压
cd /opt/bigdata/software
tar -zxvf spark-1.6.3-bin-hadoop2.6.tgz -C /opt/bigdata/install/
cd /opt/bigdata/install
mv spark-1.6.3-bin-hadoop2.6 spark-1.6.3

# 配置环境变量
echo 'export SPARK_HOME=/opt/bigdata/install/spark-1.6.3' >> ~/.bashrc
echo 'export PATH=$PATH:$SPARK_HOME/bin:$SPARK_HOME/sbin' >> ~/.bashrc
source ~/.bashrc

# 配置spark-env.sh
cd $SPARK_HOME/conf
cp spark-env.sh.template spark-env.sh
vim spark-env.sh

# 添加：
export JAVA_HOME=/opt/bigdata/install/jdk8
export HADOOP_HOME=/opt/bigdata/install/hadoop-2.6.5
export HADOOP_CONF_DIR=$HADOOP_HOME/etc/hadoop
export SPARK_MASTER_IP=localhost
export SPARK_WORKER_MEMORY=1g
export SPARK_WORKER_CORES=1
export SPARK_DRIVER_MEMORY=1g

# 配置spark-defaults.conf
cp spark-defaults.conf.template spark-defaults.conf
vim spark-defaults.conf

# 添加：
spark.master                     local[*]
spark.serializer                 org.apache.spark.serializer.KryoSerializer
spark.driver.memory              1g
spark.executor.memory            1g

# 测试Spark
spark-shell --master local[2]
# 在scala命令行执行：sc.parallelize(1 to 100).count()
# 应该输出：res0: Long = 100
# 用:quit退出
```

## 步骤8：部署Kafka

```bash
# 解压
cd /opt/bigdata/software
tar -zxvf kafka_2.11-0.10.2.2.tgz -C /opt/bigdata/install/
cd /opt/bigdata/install
mv kafka_2.11-0.10.2.2 kafka-0.10.2.2

# 配置环境变量
echo 'export KAFKA_HOME=/opt/bigdata/install/kafka-0.10.2.2' >> ~/.bashrc
echo 'export PATH=$PATH:$KAFKA_HOME/bin' >> ~/.bashrc
source ~/.bashrc

# 创建日志目录
mkdir -p /opt/bigdata/install/kafka-0.10.2.2/kafka-logs

# 配置server.properties
vim $KAFKA_HOME/config/server.properties

# 修改：
broker.id=0
listeners=PLAINTEXT://localhost:9092
log.dirs=/opt/bigdata/install/kafka-0.10.2.2/kafka-logs
zookeeper.connect=localhost:2181
num.partitions=1

# 启动Zookeeper（kafka自带）
zookeeper-server-start.sh -daemon $KAFKA_HOME/config/zookeeper.properties

# 等待几秒后启动Kafka
kafka-server-start.sh -daemon $KAFKA_HOME/config/server.properties

# 验证
jps
# 应该看到：QuorumPeerMain, Kafka

# 测试（创建topic）
kafka-topics.sh --create --zookeeper localhost:2181 --replication-factor 1 --partitions 1 --topic test
# 查看topic
kafka-topics.sh --list --zookeeper localhost:2181
# 应该看到test
```

## 步骤9：部署Redis 6.2.14（需要编译）

```bash
# 安装编译依赖
sudo yum install -y gcc gcc-c++ make tcl

# 解压
cd /opt/bigdata/software
tar -zxvf redis-6.2.14.tar.gz -C /opt/bigdata/install/
cd /opt/bigdata/install/redis-6.2.14

# 编译
make MALLOC=libc

# 编译测试（可选，耗时较长）
# make test

# 安装
sudo make PREFIX=/opt/bigdata/install/redis install

# 配置
mkdir -p /opt/bigdata/install/redis/conf
mkdir -p /opt/bigdata/install/redis/data
mkdir -p /opt/bigdata/install/redis/logs
cp redis.conf /opt/bigdata/install/redis/conf/

# 修改配置文件
vim /opt/bigdata/install/redis/conf/redis.conf

# 修改以下配置：
bind 0.0.0.0
port 6379
daemonize yes
pidfile /var/run/redis_6379.pid
logfile /opt/bigdata/install/redis/logs/redis.log
dir /opt/bigdata/install/redis/data
requirepass redis123

# 配置环境变量
echo 'export REDIS_HOME=/opt/bigdata/install/redis' >> ~/.bashrc
echo 'export PATH=$PATH:$REDIS_HOME/bin' >> ~/.bashrc
source ~/.bashrc

# 启动Redis
redis-server /opt/bigdata/install/redis/conf/redis.conf

# 验证
redis-cli -a redis123 ping
# 应该输出：PONG
```

## 步骤10：部署Elasticsearch 6.8.23

```bash
# 解压
cd /opt/bigdata/software
tar -zxvf elasticsearch-6.8.23.tar.gz -C /opt/bigdata/install/
cd /opt/bigdata/install
mv elasticsearch-6.8.23 elasticsearch-6.8.23

# 创建数据和日志目录
mkdir -p /opt/bigdata/install/elasticsearch-6.8.23/data
mkdir -p /opt/bigdata/install/elasticsearch-6.8.23/logs

# 修改配置
vim elasticsearch-6.8.23/config/elasticsearch.yml

# 修改：
cluster.name: bigdata-cluster
node.name: node-1
path.data: /opt/bigdata/install/elasticsearch-6.8.23/data
path.logs: /opt/bigdata/install/elasticsearch-6.8.23/logs
network.host: 0.0.0.0
http.port: 9200
discovery.zen.ping.unicast.hosts: ["localhost"]
discovery.zen.minimum_master_nodes: 1

# 修改系统参数（root用户执行）
sudo echo "vm.max_map_count=262144" | sudo tee -a /etc/sysctl.conf
sudo sysctl -p

# 修改jvm.options，调整内存（根据虚拟机内存调整）
vim elasticsearch-6.8.23/config/jvm.options
# 修改：
-Xms512m
-Xmx512m

# 启动ES（不能用root用户）
cd /opt/bigdata/install/elasticsearch-6.8.23
./bin/elasticsearch -d

# 验证（等待约30秒）
curl http://localhost:9200
# 应该看到JSON信息，包含"tagline" : "You Know, for Search"
```

## 步骤11：部署Kibana 6.8.23

```bash
# 解压
cd /opt/bigdata/software
tar -zxvf kibana-6.8.23-linux-x86_64.tar.gz -C /opt/bigdata/install/
cd /opt/bigdata/install
mv kibana-6.8.23-linux-x86_64 kibana-6.8.23

# 修改配置
vim kibana-6.8.23/config/kibana.yml

# 修改：
server.port: 5601
server.host: "0.0.0.0"
elasticsearch.hosts: ["http://localhost:9200"]
kibana.index: ".kibana"

# 启动Kibana
cd kibana-6.8.23
nohup ./bin/kibana &

# 验证
# 浏览器访问：http://localhost:5601
```

## 步骤12：部署XXL-Job

```bash
# 下载XXL-Job（如果之前没下载）
cd /opt/bigdata/software
wget https://github.com/xuxueli/xxl-job/archive/refs/tags/2.3.1.tar.gz -O xxl-job-2.3.1.tar.gz
tar -zxvf xxl-job-2.3.1.tar.gz

# 初始化数据库（MySQL）
# 找到文件：xxl-job-2.3.1/doc/db/tables_xxl_job.sql
# 上传到虚拟机，然后执行：
mysql -uroot -proot123 < /opt/bigdata/software/xxl-job-2.3.1/doc/db/tables_xxl_job.sql

# 下载编译好的jar（或者自己编译）
cd /opt/bigdata/software
wget https://repo1.maven.org/maven2/com/xuxueli/xxl-job/xxl-job-admin/2.3.1/xxl-job-admin-2.3.1.jar

# 创建目录
mkdir -p /opt/bigdata/install/xxl-job-2.3.1
mv xxl-job-admin-2.3.1.jar /opt/bigdata/install/xxl-job-2.3.1/

# 创建配置文件
vim /opt/bigdata/install/xxl-job-2.3.1/application.properties

# 内容：
server.port=8080
spring.datasource.url=jdbc:mysql://localhost:3306/xxl_job?useUnicode=true&characterEncoding=UTF-8&autoReconnect=true&serverTimezone=Asia/Shanghai
spring.datasource.username=root
spring.datasource.password=root123
spring.datasource.driver-class-name=com.mysql.jdbc.Driver
xxl.job.accessToken=
xxl.job.admin.addresses=http://localhost:8080/xxl-job-admin

# 启动
cd /opt/bigdata/install/xxl-job-2.3.1
nohup java -jar xxl-job-admin-2.3.1.jar --spring.config.location=application.properties &

# 验证
# 浏览器访问：http://localhost:8080/xxl-job-admin
# 账号：admin，密码：123456
```

---

## 常用端口总结

| 组件 | 端口 | Web UI |
|------|------|--------|
| HDFS NameNode | 9000 | http://localhost:50070 |
| YARN ResourceManager | 8032 | http://localhost:8088 |
| MySQL | 3306 | - |
| Hive | 10000 | - |
| Spark Master | 7077 | http://localhost:8080 |
| Kafka | 9092 | - |
| Zookeeper | 2181 | - |
| Redis | 6379 | - |
| Elasticsearch | 9200 | http://localhost:9200 |
| Kibana | 5601 | http://localhost:5601 |
| XXL-Job Admin | 8080 | http://localhost:8080/xxl-job-admin |

---

## 启动/停止脚本

可以创建统一的启动和停止脚本放在 `/opt/bigdata/install/` 目录下，方便管理。
