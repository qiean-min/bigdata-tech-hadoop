# Hadoop 配置文件说明

本目录包含Hadoop 2.6.5伪分布式模式的核心配置文件。

## 配置文件列表

| 文件名 | 说明 |
|--------|------|
| hadoop-env.sh | Hadoop环境变量配置（主要配置JAVA_HOME） |
| core-site.xml | Hadoop核心配置（HDFS地址、临时目录） |
| hdfs-site.xml | HDFS配置（副本数、NameNode/DataNode数据目录） |
| mapred-site.xml | MapReduce配置（YARN框架、历史服务器） |
| yarn-site.xml | YARN配置（ResourceManager、NodeManager参数） |

## 部署到虚拟机

将配置文件上传到虚拟机的 `/opt/bigdata/services/hadoop/etc/hadoop/` 目录：

```bash
# 在Windows PowerShell执行（替换虚拟机IP）
scp d:\bigdata-project\bigdata-tech-hadoop\config\hadoop\*.xml hadoop@虚拟机IP:/opt/bigdata/services/hadoop/etc/hadoop/
scp d:\bigdata-project\bigdata-tech-hadoop\config\hadoop\*.sh hadoop@虚拟机IP:/opt/bigdata/services/hadoop/etc/hadoop/
```

或者在虚拟机中手动编辑对应配置文件。

## 目录结构

```
/opt/bigdata/services/hadoop/
├── etc/hadoop/          # 配置文件目录
│   ├── hadoop-env.sh
│   ├── core-site.xml
│   ├── hdfs-site.xml
│   ├── mapred-site.xml
│   └── yarn-site.xml
├── data/
│   ├── namenode/        # NameNode元数据
│   └── datanode/        # DataNode数据
└── tmp/                 # 临时文件
```
