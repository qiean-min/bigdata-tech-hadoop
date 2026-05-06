package com.bigdata.etl

object AppConfig {

    // ========== Kafka ==========
    val KAFKA_BOOTSTRAP_SERVERS = "localhost:9092"
    val KAFKA_ZOOKEEPER = "localhost:2181"
    val KAFKA_TOPIC = "order_events"
    val KAFKA_GROUP_ID = "order_consumer_group"

    // ========== MySQL ==========
    val MYSQL_HOST = "localhost"
    val MYSQL_PORT = 3306
    val MYSQL_DB = "userprofile"
    val MYSQL_USER = "root"
    val MYSQL_PASSWORD = "root123"
    val MYSQL_URL = s"jdbc:mysql://$MYSQL_HOST:$MYSQL_PORT/$MYSQL_DB?useUnicode=true&characterEncoding=UTF-8&useSSL=false"

    // ========== Redis ==========
    val REDIS_HOST = "localhost"
    val REDIS_PORT = 6379
    val REDIS_PASSWORD = "redis123"
    val REDIS_TTL_SECONDS = 3600

    // ========== Hive ==========
    val HIVE_DATABASE = "userprofile"

    // ========== 数据文件 ==========
    val DATA_DIR = "/opt/bigdata/data"
    val CSV_FILES = List(
        "order_index_test.csv",
        "mediamatch_userevent.csv",
        "mediamatch_usermsg.csv",
        "mmconsume_billevents.csv",
        "media_index_test.csv"
    )

    // ========== Spark ==========
    val SPARK_MASTER = "local[*]"
    val SPARK_DRIVER_MEMORY = "1g"
    val SPARK_EXECUTOR_MEMORY = "512m"
    val SPARK_STREAMING_BATCH_INTERVAL = 30

    // ========== JAR 部署路径 ==========
    val SPARK_ETL_JAR = "/opt/bigdata/jars/spark-etl.jar"
}
