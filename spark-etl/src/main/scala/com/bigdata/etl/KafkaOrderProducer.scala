package com.bigdata.etl

import java.util.Properties
import org.apache.kafka.clients.producer.{KafkaProducer, ProducerRecord}
import scala.io.Source

object KafkaOrderProducer {
    def main(args: Array[String]): Unit = {
        println("========== 开始Kafka数据生产 ==========")
        
        val props = new Properties()
        props.put("bootstrap.servers", "localhost:9092")
        props.put("key.serializer", "org.apache.kafka.common.serialization.StringSerializer")
        props.put("value.serializer", "org.apache.kafka.common.serialization.StringSerializer")
        
        val producer = new KafkaProducer[String, String](props)
        val topic = "order_events"
        
        val csvFiles = List(
            "order_index_test.csv",
            "mediamatch_userevent.csv",
            "mediamatch_usermsg.csv",
            "mmconsume_billevents.csv",
            "media_index_test.csv"
        )
        
        var totalSent = 0
        
        csvFiles.foreach { file =>
            val csvFile = s"/opt/bigdata/data/$file"
            println(s"正在处理文件: $file")
            
            try {
                val source = Source.fromFile(csvFile)
                val linesIter = source.getLines()
                var lineCount = 0
                var index = 0
                
                // 逐行处理，不加载到内存
                linesIter.foreach { line =>
                    lineCount += 1
                    if (lineCount > 1) {  // 跳过表头
                        val parts = line.split(";")
                        if (parts.length >= 20) {
                            val orderId = if (parts(18).trim.nonEmpty) parts(18) else s"order_${file}_$index"
                            val userId = if (parts(0).trim.nonEmpty) parts(0) else s"user_${file}_$index"
                            
                            val record = new ProducerRecord[String, String](topic, orderId, line)
                            producer.send(record)
                            
                            totalSent += 1
                            if (totalSent % 10000 == 0) {
                                println(s"已发送 $totalSent 条记录...")
                            }
                        }
                        index += 1
                    }
                }
                println(s"$file 共处理 $lineCount 行")
                source.close()
            } catch {
                case e: Exception => 
                    println(s"处理文件 $file 时出错: ${e.getMessage}")
            }
        }
        
        producer.close()
        println(s"========== Kafka数据生产完成，共发送 $totalSent 条记录 ==========")
    }
}
