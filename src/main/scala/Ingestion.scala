import org.apache.spark.sql.{SaveMode, SparkSession}
import org.apache.spark.sql.functions.{lit, max}
import org.apache.hadoop.fs.{FileSystem, Path}
import java.net.URI

object Ingestion {
  def main(args: Array[String]): Unit = {

    // ===== 1. Parse arguments =====
    if (args.length < 4) {
      println("Usage: --tblName <table> --executionDate <yyyy-mm-dd>")
      System.exit(1)
    }

    var tblName = ""
    var executionDate = ""

    args.sliding(2, 2).toList.collect {
      case Array("--tblName", argTblName: String) =>
        tblName = argTblName
      case Array("--executionDate", argExecutionDate: String) =>
        executionDate = argExecutionDate
    }

    val Array(year, month, day) = executionDate.split("-")

    // ===== 2. Spark Session =====
    val spark = SparkSession
      .builder()
      .appName("Ingestion - from MYSQL to HIVE")
      .config("spark.hadoop.fs.defaultFS", "hdfs://namenode:9000") // FIX QUAN TRỌNG
      .config("spark.sql.parquet.mergeSchema", "true")
      .getOrCreate()

    // ===== 3. HDFS config =====
    val hdfsUri = "hdfs://namenode:9000"
    val tblLocation = s"$hdfsUri/datalake/$tblName"

    val fs = FileSystem.get(new URI(hdfsUri), spark.sparkContext.hadoopConfiguration)

    val path = new Path(tblLocation)
    val exists = fs.exists(path)

    println(s"Checking HDFS path: $tblLocation")
    println(s"Exists: $exists")

    // ===== 4. Build query incremental =====
    var tblQuery = ""

    if (exists) {
      println("Incremental load")

      val df = spark.read.parquet(tblLocation)

      val record_id = df
        .agg(max("id"))
        .head()
        .get(0)
        .toString
        .toLong

      println(s"Last ID in datalake: $record_id")

      tblQuery = s"(SELECT * FROM $tblName WHERE id > $record_id) tmp"

    } else {
      println("Full load")
      tblQuery = s"(SELECT * FROM $tblName) tmp"
    }

    // ===== 5. Read from MySQL =====
    val jdbcDF = spark.read
      .format("jdbc")
      // 1. Đổi Port thành 3306 
      // 2. Thêm allowPublicKeyRetrieval=true để vượt qua lỗi Plugin mysql_native_password
      .option("url", "jdbc:mysql://host.docker.internal:3306/cong_ty_cua_tui?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true")
      .option("driver", "com.mysql.cj.jdbc.Driver")
      .option("dbtable", tblQuery)
      // 3. Đổi User và Password theo tài khoản bạn vừa ALTER trong DBeaver
      .option("user", "nghiapham")
      .option("password", "nghiapham") 
      .option("fetchSize", "10000")
      .load()

    println(s"Rows read from MySQL: ${jdbcDF.count()}")

    // ===== 6. Add partition columns =====
    val outputDF = jdbcDF
      .withColumn("year", lit(year))
      .withColumn("month", lit(month))
      .withColumn("day", lit(day))

    // ===== 7. Write to HDFS =====
    outputDF.write
      .partitionBy("year", "month", "day")
      .mode(SaveMode.Append)
      .parquet(tblLocation)

    println(s"Data written to: $tblLocation")

    spark.stop()
  }
}
