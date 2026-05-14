# 软件包下载

所有软件包下载到虚拟机 `/opt/bigdata/software/` 目录下。

```bash
cd /opt/bigdata/software
```

---

## curl / wget 说明

部分镜像站有防爬虫设置，wget 需要设置浏览器 UA：

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" [下载链接]
```

---

## 下载链接

### JDK 8（清华镜像）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://mirror.tuna.tsinghua.edu.cn/Adoptium/8/jdk/x64/linux/OpenJDK8U-jdk_x64_linux_hotspot_8u482b08.tar.gz
```

### Hadoop 2.6.5（Apache 归档）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/hadoop/common/hadoop-2.6.5/hadoop-2.6.5.tar.gz
```

### MySQL 5.7（华为云镜像）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://mirrors.huaweicloud.com/mysql/Downloads/MySQL-5.7/mysql-5.7.33-linux-glibc2.12-x86_64.tar.gz
```

### Hive 1.1.1（Apache 归档）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/hive/hive-1.1.1/apache-hive-1.1.1-bin.tar.gz
```

### Spark 1.6.3（Apache 归档）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/spark/spark-1.6.3/spark-1.6.3-bin-hadoop2.6.tgz
```

### Kafka 0.10.2.2（Apache 归档）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/kafka/0.10.2.2/kafka_2.11-0.10.2.2.tgz
```

### Redis 6.2.14（官方源码，需手动编译）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://download.redis.io/releases/redis-6.2.14.tar.gz
```

编译依赖验证：

```bash
gcc --version | head -1       # 应显示 gcc (GCC) 4.8.5
make --version | head -1      # GNU Make 3.82
ldd --version | head -1       # ldd (GNU libc) 2.17
ldconfig -p | grep libatomic  # 确认 libatomic 存在
```

如果缺少 `libatomic`：`sudo yum install -y libatomic`

### Elasticsearch 6.8.23（官方）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://artifacts.elastic.co/downloads/elasticsearch/elasticsearch-6.8.23.tar.gz
```

### Kibana 6.8.23（官方）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://artifacts.elastic.co/downloads/kibana/kibana-6.8.23-linux-x86_64.tar.gz
```

### Logstash 6.8.23（官方）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://artifacts.elastic.co/downloads/logstash/logstash-6.8.23.tar.gz
```

### MySQL JDBC 驱动

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://repo1.maven.org/maven2/mysql/mysql-connector-java/5.1.49/mysql-connector-java-5.1.49.jar
```

### XXL-Job 2.3.1 源码

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://github.com/xuxueli/xxl-job/archive/refs/tags/2.3.1.tar.gz -O xxl-job-2.3.1.tar.gz
```

### Maven 3.6.3（Apache 归档）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/maven/maven-3/3.6.3/binaries/apache-maven-3.6.3-bin.tar.gz
```
