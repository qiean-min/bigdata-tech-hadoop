package com.bigdata.etl

import org.apache.spark.SparkConf
import org.apache.spark.sql.{SQLContext, SaveMode, Row}
import org.apache.spark.sql.hive.HiveContext
import org.apache.spark.sql.types.{StructType, StructField, StringType, DoubleType, IntegerType}
import org.apache.spark.sql.functions._
import org.apache.spark.streaming.{Seconds, StreamingContext}
import org.apache.spark.streaming.kafka._

object KafkaOrderConsumer {
    def main(args: Array[String]): Unit = {
        println("========== 开始Kafka数据消费 ==========")
        
        val conf = new SparkConf()
            .setAppName("KafkaOrderConsumer")
            .setMaster("local[2]")
            .set("spark.driver.memory", "4g")
            .set("spark.executor.memory", "4g")
            .set("spark.driver.maxResultSize", "2g")
        
        val ssc = new StreamingContext(conf, Seconds(30))
        val hiveContext = new HiveContext(ssc.sparkContext)
        
        import hiveContext.implicits._
        
        val kafkaParams: Map[String, String] = Map(
            "zookeeper.connect" -> "localhost:2181",
            "group.id" -> "order_consumer_group",
            "zookeeper.session.timeout.ms" -> "500",
            "zookeeper.sync.time.ms" -> "250",
            "auto.commit.interval.ms" -> "1000"
        )
        
        val topic = "order_events"
        val topics: Map[String, Int] = Map(topic -> 1)
        
        val messages = KafkaUtils.createStream[
            String, 
            String, 
            kafka.serializer.StringDecoder, 
            kafka.serializer.StringDecoder
        ](
            ssc,
            kafkaParams,
            topics,
            org.apache.spark.storage.StorageLevel.DISK_ONLY
        )
        
        val lines: org.apache.spark.streaming.dstream.DStream[String] = messages.map(_._2)
        
        lines.foreachRDD { rdd =>
            if (!rdd.isEmpty()) {
                val count = rdd.count()
                println(s"接收到 $count 条记录")
                
                val schema = new StructType()
                    .add(StructField("order_id", StringType, nullable = true))
                    .add(StructField("user_id", StringType, nullable = true))
                    .add(StructField("product_id", StringType, nullable = true))
                    .add(StructField("amount", DoubleType, nullable = true))
                    .add(StructField("create_time", StringType, nullable = true))
                
                val rowRDD = rdd.zipWithIndex.map(pair => {
                    val line = pair._1.asInstanceOf[String]
                    val index = pair._2
                    val parts = line.split(";")
                    if (parts.length >= 20) {
                        val userId = if (parts(0).trim.nonEmpty) parts(0) else s"user_$index"
                        val orderId = if (parts(18).trim.nonEmpty) parts(18) else s"order_$index"
                        val amount = try {
                            val costStr = parts(14)
                            if (costStr == "NULL" || costStr.trim.isEmpty) 0.0 else costStr.toDouble
                        } catch { case _: Exception => 0.0 }
                        val createTime = if (parts(2).trim.nonEmpty) parts(2) else ""
                        val productId = if (parts(5).trim.nonEmpty) parts(5) else ""
                        
                        Row(orderId, userId, productId, amount, createTime)
                    } else {
                        Row(s"order_$index", s"user_$index", "", 0.0, "")
                    }
                })
                
                val df = hiveContext.createDataFrame(rowRDD, schema)
                
                hiveContext.sql("CREATE DATABASE IF NOT EXISTS userprofile")
                df.write.mode(SaveMode.Append).saveAsTable("userprofile.ods_user_orders_streaming")
                
                println(s"已保存 $count 条记录到Hive表 ods_user_orders_streaming")
            }
        }
        
        ssc.start()
        ssc.awaitTermination()
    }
}
