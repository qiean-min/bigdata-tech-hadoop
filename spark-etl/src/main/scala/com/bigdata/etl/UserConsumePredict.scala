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

object UserConsumePredict {
    def main(args: Array[String]): Unit = {
        val conf = new SparkConf().setAppName("UserConsumePredict").setMaster("local[2]")
        val sc = new org.apache.spark.SparkContext(conf)
        val hiveContext = new HiveContext(sc)
        
        import hiveContext.implicits._
        
        println("========== 开始用户消费能力SVM模型训练 ==========")
        
        // 1. 从Hive读取数据
        println("1. 从Hive读取用户标签数据")
        hiveContext.sql("CREATE DATABASE IF NOT EXISTS userprofile")
        
        val userTagsDF = try {
            hiveContext.sql("SELECT * FROM userprofile.dws_user_tags")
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
        println("模型训练完成！")
        
        // 5. 模型评估
        println("\n5. 模型评估")
        val predictionAndLabels = testData.map { point =>
            val prediction = model.predict(point.features)
            (prediction, point.label)
        }
        
        val metrics = new BinaryClassificationMetrics(predictionAndLabels)
        
        // 计算准确率
        val accuracy = predictionAndLabels.filter(x => x._1 == x._2).count().toDouble / testData.count()
        
        println(s"准确率: ${accuracy}")
        
        // 计算AUC
        val auROC = metrics.areaUnderROC()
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
            val prediction = model.predict(features)
            (userId, prediction)
        }
        
        val tempPredictionDF = predictions.toDF("user_id", "prediction")
        val predictionDF = tempPredictionDF.select(
            col("user_id"),
            col("prediction"),
            col("prediction").cast(IntegerType).alias("predict_result"),
            lit(0.5).alias("predict_probability")
        )
        
        predictionDF.write.mode(SaveMode.Overwrite).saveAsTable("userprofile.user_consume_predictions")
        
        // 7. 写入MySQL
        println("\n7. 写入MySQL")
        writePredictionsToMySQL(predictionDF)
        
        sc.stop()
        println("========== 用户消费能力预测模型训练完成 ==========")
    }
    
    def writePredictionsToMySQL(df: org.apache.spark.sql.DataFrame): Unit = {
        df.foreachPartition(rows => {
            var conn: Connection = null
            var pstmt: PreparedStatement = null
            
            try {
                conn = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/userprofile?useUnicode=true&characterEncoding=UTF-8&useSSL=false",
                    "root",
                    "root123"
                )
                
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
}
