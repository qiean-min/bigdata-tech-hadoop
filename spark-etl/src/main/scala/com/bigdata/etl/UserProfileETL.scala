package com.bigdata.etl

import org.apache.spark.SparkConf
import org.apache.spark.sql.{SQLContext, SaveMode, Row}
import org.apache.spark.sql.hive.HiveContext
import org.apache.spark.sql.types.{StructType, StructField, StringType, DoubleType, IntegerType}
import org.apache.spark.sql.functions._
import java.sql.{Connection, DriverManager, PreparedStatement}
import redis.clients.jedis.Jedis

object UserProfileETL {
    def main(args: Array[String]): Unit = {
        val conf = new SparkConf().setAppName("UserProfileETL").setMaster(AppConfig.SPARK_MASTER)
        val sc = new org.apache.spark.SparkContext(conf)
        val hiveContext = new HiveContext(sc)

        import hiveContext.implicits._

        println("========== 开始执行用户画像ETL ==========")

        // ========== 步骤1：ODS层 - 从Hive读取Kafka采集的数据 ==========
        println("1. 从Hive ODS层读取Kafka采集的数据")

        hiveContext.sql(s"CREATE DATABASE IF NOT EXISTS ${AppConfig.HIVE_DATABASE}")

        // 从Hive的ODS表读取数据（Kafka采集的数据）
        val combinedDF = try {
            val df = hiveContext.sql(s"SELECT * FROM ${AppConfig.HIVE_DATABASE}.ods_user_orders_streaming")
            println(s"从Hive ODS表读取完成，共 ${df.count()} 条记录")
            df
        } catch {
            case e: Exception =>
                println("Hive ODS表不存在，请先运行KafkaOrderConsumer采集数据！")
                println("错误信息: " + e.getMessage)
                sys.exit(1)
        }

        println(s"所有文件合并完成，共 ${combinedDF.count()} 条记录")
        combinedDF.show(5, false)

        // ========== 步骤2：DWD层 - 完善数据预处理 ==========
        println("\n2. DWD层 - 数据预处理")

        val tempDF1 = combinedDF
            // 空值处理
            .na.fill(Map(
                "order_id" -> "N/A",
                "user_id" -> "N/A",
                "product_id" -> "N/A",
                "amount" -> 0.0,
                "create_time" -> "N/A"
            ))
            // 数据精度处理：保留2位小数
            .withColumn("amount_rounded", round(col("amount"), 2))
            .drop("amount")

        val tempDF2 = tempDF1.select(
            col("order_id"),
            col("user_id"),
            col("product_id"),
            col("create_time"),
            col("amount_rounded").alias("amount")
        )

        val cleanedDF = tempDF2
            // 过滤无效数据
            .filter(col("user_id") !== "N/A")
            .filter(col("user_id").isNotNull)
            .filter(col("amount") >= 0)
            // 去重
            .dropDuplicates(Seq("order_id"))

        println(s"预处理完成，有效记录: ${cleanedDF.count()}")
        cleanedDF.show(5, false)

        // ========== 步骤3：DWS层 - 特征工程和标签生成 ==========
        println("\n3. DWS层 - 特征工程和用户标签生成")

        val userTagsDF = cleanedDF.groupBy("user_id").agg(
            countDistinct("order_id").alias("order_count"),
            sum("amount").alias("total_amount"),
            avg("amount").alias("avg_amount"),
            max("amount").alias("max_amount"),
            min("amount").alias("min_amount"),
            countDistinct("product_id").alias("product_count")
        ).withColumn("consume_level",
            when(col("total_amount") > 1000, "高消费")
            .when(col("total_amount") > 500, "中消费")
            .otherwise("低消费")
        ).withColumn("active_level",
            when(col("order_count") > 10, "非常活跃")
            .when(col("order_count") > 5, "活跃")
            .when(col("order_count") > 2, "一般")
            .otherwise("不活跃")
        ).withColumn("price_level",
            when(col("avg_amount") > 50, "高消费力")
            .when(col("avg_amount") > 20, "中消费力")
            .otherwise("低消费力")
        )

        println(s"用户标签数据量: ${userTagsDF.count()}")
        println("用户标签数据样例:")
        userTagsDF.show(10, false)

        // ========== 保存到Hive表 ==========
        println("\n4. 保存到Hive")
        hiveContext.sql(s"CREATE DATABASE IF NOT EXISTS ${AppConfig.HIVE_DATABASE}")

        combinedDF.write.mode(SaveMode.Overwrite).saveAsTable(s"${AppConfig.HIVE_DATABASE}.ods_user_orders")
        println("ODS表创建完成")

        cleanedDF.write.mode(SaveMode.Overwrite).saveAsTable(s"${AppConfig.HIVE_DATABASE}.dwd_user_orders")
        println("DWD表创建完成")

        userTagsDF.write.mode(SaveMode.Overwrite).saveAsTable(s"${AppConfig.HIVE_DATABASE}.dws_user_tags")
        println("DWS表创建完成")

        // ========== 写入MySQL ==========
        println("\n5. 写入用户标签到MySQL")
        writeUserTagsToMySQL(userTagsDF)
        println("MySQL写入完成")

        // ========== 写入Redis ==========
        println("\n6. 写入热点用户标签到Redis")
        writeUserTagsToRedis(userTagsDF)
        println("Redis写入完成")

        sc.stop()
        println("========== 用户画像ETL执行完成 ==========")
    }

    def writeUserTagsToMySQL(df: org.apache.spark.sql.DataFrame): Unit = {
        df.foreachPartition(rows => {
            var conn: Connection = null
            var pstmt: PreparedStatement = null

            try {
                conn = DriverManager.getConnection(AppConfig.MYSQL_URL, AppConfig.MYSQL_USER, AppConfig.MYSQL_PASSWORD)

                val sql = """
                    INSERT INTO user_tag (user_id, user_name, age, age_level, gender,
                        active_level, total_amount, consume_level, create_time, update_time)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW(), NOW())
                    ON DUPLICATE KEY UPDATE
                        user_name = VALUES(user_name),
                        age = VALUES(age),
                        age_level = VALUES(age_level),
                        gender = VALUES(gender),
                        active_level = VALUES(active_level),
                        total_amount = VALUES(total_amount),
                        consume_level = VALUES(consume_level),
                        update_time = NOW()
                """

                pstmt = conn.prepareStatement(sql)

                var count = 0
                rows.foreach(row => {
                    val userId = row.getAs[String]("user_id")
                    val orderCount = row.getAs[Long]("order_count")
                    val totalAmount = row.getAs[Double]("total_amount")
                    val avgAmount = row.getAs[Double]("avg_amount")
                    val consumeLevel = row.getAs[String]("consume_level")
                    val activeLevel = row.getAs[String]("active_level")

                    count += 1
                    if (count <= 10) {
                        println(s"写入MySQL[${count}]: user_id=${userId}, total_amount=${totalAmount}")
                    }

                    pstmt.setString(1, userId)
                    pstmt.setString(2, s"用户${userId}")
                    val age = 20 + (userId.hashCode.abs % 30)
                    pstmt.setInt(3, age)
                    val ageLevel = if (age > 30) "中年" else "青年"
                    val gender = if (userId.hashCode % 2 == 0) "男" else "女"
                    pstmt.setString(4, ageLevel)
                    pstmt.setString(5, gender)
                    pstmt.setString(6, activeLevel)
                    pstmt.setDouble(7, totalAmount)
                    pstmt.setString(8, consumeLevel)

                    pstmt.addBatch()
                })

                val result = pstmt.executeBatch()
                println(s"批次写入完成: ${result.length} 条记录")

            } catch {
                case e: Exception =>
                    e.printStackTrace()
                    throw e
            } finally {
                if (pstmt != null) pstmt.close()
                if (conn != null) conn.close()
            }
        })
    }

    def writeUserTagsToRedis(df: org.apache.spark.sql.DataFrame): Unit = {
        df.foreachPartition(rows => {
            var jedis: Jedis = null

            try {
                jedis = new Jedis(AppConfig.REDIS_HOST, AppConfig.REDIS_PORT)
                jedis.auth(AppConfig.REDIS_PASSWORD)

                var count = 0
                rows.foreach(row => {
                    val userId = row.getAs[String]("user_id")
                    val totalAmount = row.getAs[Double]("total_amount")
                    val consumeLevel = row.getAs[String]("consume_level")
                    val activeLevel = row.getAs[String]("active_level")
                    val orderCount = row.getAs[Long]("order_count")

                    val redisKey = "user:tag:" + userId
                    val pipeline = jedis.pipelined()
                    pipeline.hset(redisKey, "userId", userId)
                    pipeline.hset(redisKey, "totalAmount", totalAmount.toString)
                    pipeline.hset(redisKey, "consumeLevel", consumeLevel)
                    pipeline.hset(redisKey, "activeLevel", activeLevel)
                    pipeline.hset(redisKey, "orderCount", orderCount.toString)
                    pipeline.expire(redisKey, AppConfig.REDIS_TTL_SECONDS.toLong)
                    pipeline.sync()

                    count += 1
                    if (count <= 10) {
                        println(s"写入Redis[${count}]: user_id=${userId}, consume_level=${consumeLevel}")
                    }
                })

                println(s"Redis写入完成: ${count} 条记录")

            } catch {
                case e: Exception =>
                    println(s"Redis写入异常: ${e.getMessage}")
                    e.printStackTrace()
            } finally {
                if (jedis != null) jedis.close()
            }
        })
    }
}
