# 软件包下载

下载到 `/opt/bigdata/software/`  目录下
可先执行
```bash
cd /opt/bigdata/software
```

## curl / wget命令说明

由于部分镜像站有防爬虫设置 所以wget命令需要设置浏览器UA信息 
以下`user-agent`是我自己模拟的 （一般情况下，使用这个UA就可以成功下载成功）

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" [下载链接]
```
## 下载JDK8

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://mirror.tuna.tsinghua.edu.cn/Adoptium/8/jdk/x64/linux/OpenJDK8U-jdk_x64_linux_hotspot_8u482b08.tar.gz
```

## 下载MySQL

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://mirrors.huaweicloud.com/mysql/Downloads/MySQL-5.7/mysql-5.7.33-linux-glibc2.12-x86_64.tar.gz
```
## 下载Redis源码 手动编译

源码下载
```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://download.redis.io/releases/redis-6.2.14.tar.gz
```

所需工具即验证命令
```bash

[nvwang@localhost software]$ gcc --version | head -1
gcc (GCC) 4.8.5 20150623 (Red Hat 4.8.5-44)
[nvwang@localhost software]$ make --version | head -1
GNU Make 3.82
[nvwang@localhost software]$ ldd --version | head -1
ldd (GNU libc) 2.17
[nvwang@localhost software]$ ldconfig -p | grep libatomic
        libatomic.so.1 (libc6,x86-64) => /lib64/libatomic.so.1
```

如果缺少`libatomic` 请执行`sudo yum install -y libatomic`

（未完待续）

## Hadoop下载

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/hadoop/common/hadoop-2.6.5/hadoop-2.6.5.tar.gz
```

## Hive下载

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/hive/hive-1.1.1/apache-hive-1.1.1-bin.tar.gz
```
## Spark下载
```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/spark/spark-1.6.3/spark-1.6.3-bin-hadoop2.6.tgz
```
## Kafaka下载
```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/kafka/0.10.2.2/kafka_2.11-0.10.2.2.tgz
```
## ElasticSearch下载

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://artifacts.elastic.co/downloads/elasticsearch/elasticsearch-6.8.23.tar.gz
```

## Kibana下载

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://artifacts.elastic.co/downloads/kibana/kibana-6.8.23-linux-x86_64.tar.gz
```
## MySQL JDBC下载
```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://repo1.maven.org/maven2/mysql/mysql-connector-java/5.1.49/mysql-connector-java-5.1.49.jar
```

## XXL-Job源码下载
```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://github.com/xuxueli/xxl-job/archive/refs/tags/2.3.1.tar.gz -O xxl-job-2.3.1.tar.gz
```

## Maven下载
```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://archive.apache.org/dist/maven/maven-3/3.6.3/binaries/apache-maven-3.6.3-bin.tar.gz
```

## Logstash下载

```bash
sudo wget --user-agent="Mozilla/5.0 (Windows NT 10.0; WOW64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/51.0.2704.103 Safari/537.36" https://artifacts.elastic.co/downloads/logstash/logstash-6.8.23.tar.gz
```
