package com.bigdata.etl

import org.apache.spark.SparkConf
import org.apache.spark.sql.{SQLContext, SaveMode, Row}
import org.apache.spark.sql.hive.HiveContext
import org.apache.spark.sql.types.{StructType, StructField, StringType, DoubleType, IntegerType}
import org.apache.spark.sql.functions._
import org.apache.spark.mllib.classification.SVMWithSGD
import org.apache.spark.mllib.regression.LabeledPoint
import org.apache.spark.mllib.linalg.Vectors
import org.apache.spark.mllib.evaluation.BinaryClassificationMetrics
import java.sql.{Connection, DriverManager, PreparedStatement}
import redis.clients.jedis.Jedis

object UserConsumePredict {
    def main(args: Array[String]): Unit = {
        val conf = new SparkConf().setAppName("UserConsumePredict").setMaster(AppConfig.SPARK_MASTER)
        val sc = new org.apache.spark.SparkContext(conf)
        val hiveContext = new HiveContext(sc)

        import hiveContext.implicits._

        println("========== 开始用户消费能力SVM模型训练 ==========")

        // 1. 从Hive读取数据
        println("1. 从Hive读取用户标签数据")
        hiveContext.sql(s"CREATE DATABASE IF NOT EXISTS ${AppConfig.HIVE_DATABASE}")

        val userTagsDF = try {
            hiveContext.sql(s"SELECT * FROM ${AppConfig.HIVE_DATABASE}.dws_user_tags")
        } catch {
            case e: Exception =>
                println("Hive表不存在，将先运行ETL...")
                sys.exit(1)
        }

        println(s"用户数据量: ${userTagsDF.count()}")
        userTagsDF.show(5, false)

        // 2. 特征工程
        println("\n2. 特征工程")
        val featureDF = userTagsDF
            .withColumn("label", when(col("total_amount") > 500, 1.0).otherwise(0.0))
            .withColumn("order_count_norm", col("order_count") / 100)
            .withColumn("total_amount_norm", col("total_amount") / 10000)
            .withColumn("avg_amount_norm", col("avg_amount") / 1000)
            .withColumn("product_count_norm", col("product_count") / 100)

        println("特征数据样例:")
        featureDF.select("user_id", "label", "order_count_norm", "total_amount_norm", "avg_amount_norm").show(10, false)

        // 3. 准备训练数据
        println("\n3. 准备训练数据")
        val labeledPoints = featureDF.rdd.map { row =>
            val label = row.getAs[Double]("label")
            val features = Vectors.dense(
                row.getAs[Long]("order_count").toDouble,
                row.getAs[Double]("total_amount"),
                row.getAs[Double]("avg_amount"),
                row.getAs[Long]("product_count").toDouble
            )
            LabeledPoint(label, features)
        }

        // 数据划分：70% 训练，30% 测试
        val splits = labeledPoints.randomSplit(Array(0.7, 0.3), seed = 12345)
        val trainingData = splits(0)
        val testData = splits(1)

        println(s"训练数据量: ${trainingData.count()}")
        println(s"测试数据量: ${testData.count()}")

        // 4. 训练SVM模型
        println("\n4. 训练SVM模型")
        val numIterations = 100
        val model = SVMWithSGD.train(trainingData, numIterations)
        // 清除默认阈值，使模型输出原始预测分数用于概率估算
        model.clearThreshold()
        println("模型训练完成！")

        // 5. 模型评估
        println("\n5. 模型评估")

        // 获取带分数的预测结果，用于计算概率
        val scoreAndLabels = testData.map { point =>
            val score = model.predict(point.features)
            val prediction = if (score > 0.0) 1.0 else 0.0
            (score, prediction, point.label)
        }

        val predictionAndLabels = scoreAndLabels.map(x => (x._2, x._3))

        // 准确率
        val accuracy = predictionAndLabels.filter(x => x._1 == x._2).count().toDouble / testData.count()
        println(s"准确率(Accuracy): ${accuracy}")

        // 精确率: TP / (TP + FP)
        val tp = predictionAndLabels.filter(x => x._1 == 1.0 && x._2 == 1.0).count().toDouble
        val fp = predictionAndLabels.filter(x => x._1 == 1.0 && x._2 == 0.0).count().toDouble
        val precision = if (tp + fp > 0) tp / (tp + fp) else 0.0
        println(s"精确率(Precision): ${precision}")

        // 召回率: TP / (TP + FN)
        val fn = predictionAndLabels.filter(x => x._1 == 0.0 && x._2 == 1.0).count().toDouble
        val recall = if (tp + fn > 0) tp / (tp + fn) else 0.0
        println(s"召回率(Recall): ${recall}")

        // F1-Score
        val f1 = if (precision + recall > 0) 2 * precision * recall / (precision + recall) else 0.0
        println(s"F1-Score: ${f1}")

        // AUC
        val binaryMetrics = new BinaryClassificationMetrics(scoreAndLabels.map(x => (x._1, x._3)))
        val auROC = binaryMetrics.areaUnderROC()
        println(s"AUC: ${auROC}")

        // 6. 预测结果保存
        println("\n6. 预测结果保存")
        val predictions = featureDF.rdd.map { row =>
            val userId = row.getAs[String]("user_id")
            val features = Vectors.dense(
                row.getAs[Long]("order_count").toDouble,
                row.getAs[Double]("total_amount"),
                row.getAs[Double]("avg_amount"),
                row.getAs[Long]("product_count").toDouble
            )
            val score = model.predict(features)
            val prediction = if (score > 0.0) 1.0 else 0.0
            // 用sigmoid近似将SVM原始分数转为概率
            val probability = 1.0 / (1.0 + math.exp(-score))
            (userId, prediction, probability)
        }

        val tempPredictionDF = predictions.toDF("user_id", "prediction", "probability")
        val predictionDF = tempPredictionDF.select(
            col("user_id"),
            col("prediction"),
            col("prediction").cast(IntegerType).alias("predict_result"),
            col("probability").alias("predict_probability")
        )

        predictionDF.write.mode(SaveMode.Overwrite).saveAsTable(s"${AppConfig.HIVE_DATABASE}.user_consume_predictions")

        // 7. 写入MySQL
        println("\n7. 写入MySQL")
        writePredictionsToMySQL(predictionDF)

        // 8. 写入Redis
        println("\n8. 写入预测结果到Redis")
        writePredictionsToRedis(predictionDF)
        println("Redis写入完成")

        sc.stop()
        println("========== 用户消费能力预测模型训练完成 ==========")
    }

    def writePredictionsToMySQL(df: org.apache.spark.sql.DataFrame): Unit = {
        df.foreachPartition(rows => {
            var conn: Connection = null
            var pstmt: PreparedStatement = null

            try {
                conn = DriverManager.getConnection(AppConfig.MYSQL_URL, AppConfig.MYSQL_USER, AppConfig.MYSQL_PASSWORD)

                val sql = """
                    INSERT INTO user_consume_predict (user_id, predict_result, predict_probability, create_time)
                    VALUES (?, ?, ?, NOW())
                    ON DUPLICATE KEY UPDATE
                        predict_result = VALUES(predict_result),
                        predict_probability = VALUES(predict_probability),
                        create_time = NOW()
                """

                pstmt = conn.prepareStatement(sql)

                var count = 0
                rows.foreach(row => {
                    val userId = row.getAs[String]("user_id")
                    val predictResult = row.getAs[Int]("predict_result")
                    val predictProbability = row.getAs[Double]("predict_probability")

                    count += 1
                    if (count <= 10) {
                        println(s"写入MySQL[${count}]: user_id=${userId}, predict_result=${predictResult}")
                    }

                    pstmt.setString(1, userId)
                    pstmt.setInt(2, predictResult)
                    pstmt.setDouble(3, predictProbability)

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

    def writePredictionsToRedis(df: org.apache.spark.sql.DataFrame): Unit = {
        df.foreachPartition(rows => {
            var jedis: Jedis = null

            try {
                jedis = new Jedis(AppConfig.REDIS_HOST, AppConfig.REDIS_PORT)
                jedis.auth(AppConfig.REDIS_PASSWORD)

                var count = 0
                rows.foreach(row => {
                    val userId = row.getAs[String]("user_id")
                    val predictResult = row.getAs[Int]("predict_result")
                    val predictProbability = row.getAs[Double]("predict_probability")

                    val redisKey = "user:predict:" + userId
                    val pipeline = jedis.pipelined()
                    pipeline.hset(redisKey, "userId", userId)
                    pipeline.hset(redisKey, "predictResult", predictResult.toString)
                    pipeline.hset(redisKey, "predictProbability", predictProbability.toString)
                    pipeline.expire(redisKey, AppConfig.REDIS_TTL_SECONDS.toLong)
                    pipeline.sync()

                    count += 1
                    if (count <= 10) {
                        println(s"写入Redis[${count}]: user_id=${userId}, predict_result=${predictResult}")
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
