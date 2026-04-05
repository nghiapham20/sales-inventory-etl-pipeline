import org.apache.spark.sql.{SaveMode, SparkSession}
import org.apache.spark.sql.functions._

object Transformation {
  def main(args: Array[String]): Unit = {
    // 1. Get arguments
    var executionDate = ""
    args.sliding(2, 2).toList.collect {
      case Array("--executionDate", argExecutionDate: String) => executionDate = argExecutionDate
    }

    if (executionDate.isEmpty) {
      println("Usage: --executionDate <yyyy-mm-dd>")
      sys.exit(1)
    }

    val runTime = executionDate.split("-")
    val year = runTime(0)
    val month = runTime(1)
    val day = runTime(2)

    // 2. Create Spark Session
    val spark = SparkSession.builder()
      .appName("ETL Hive")
      .config("spark.sql.catalogImplementation", "hive")
      .config("hive.metastore.uris", "thrift://hive-metastore:9083") 
      .config("spark.sql.warehouse.dir", "hdfs://namenode:9000/warehouse")
      .config("hive.exec.dynamic.partition", "true")
      .config("hive.exec.dynamic.partition.mode", "nonstrict")
      .enableHiveSupport()
      .getOrCreate()

    import spark.implicits._

    // 3. Load data from datalake
    val ordersDF = spark.read.parquet("hdfs://namenode:9000/datalake/orders").drop("year", "month", "day")
    val orderDetailDF = spark.read.parquet("hdfs://namenode:9000/datalake/order_detail").drop("year", "month", "day")
    val productsDF = spark.read.parquet("hdfs://namenode:9000/datalake/products").drop("year", "month", "day", "created_at")
    val inventoryDF = spark.read.parquet("hdfs://namenode:9000/datalake/inventory").drop("year", "month", "day")

    // 4. Join DataFrames (ĐỔI SANG LEFT JOIN ĐỂ ÉP GIỮ LẠI DỮ LIỆU)
    val preDF = ordersDF.as("orders")
      .filter(to_date($"orders.created_at") === lit(executionDate))
      .join(orderDetailDF.as("detail"), $"orders.id" === $"detail.order_id", "left")
      .join(productsDF.as("products"), $"orders.product_id" === $"products.id", "left")
      .join(inventoryDF.as("inventory"), $"products.inventory_id" === $"inventory.id", "left")

    // 5. Aggregate data (XỬ LÝ NULL DO LEFT JOIN)
    val resultDF = preDF.groupBy(
        coalesce($"products.Make", lit("Unknown")).as("Make"),
        coalesce($"products.Model", lit("Unknown")).as("Model"),
        coalesce($"products.Category", lit("Unknown")).as("Category"),
        $"orders.product_id",
        coalesce($"inventory.quantity", lit(0)).as("inv_quantity")
      )
      .agg(
        sum(coalesce($"orders.quantity", lit(0))).as("Sales"),
        sum(coalesce($"detail.total", lit(0.0))).as("Revenue")
      )
      .withColumn("LeftOver", col("inv_quantity") - col("Sales"))
      .withColumn("year", lit(year))
      .withColumn("month", lit(month))
      .withColumn("day", lit(day))
      .select("Make", "Model", "Category", "Sales", "Revenue", "LeftOver", "year", "month", "day")

    // IN RA MÀN HÌNH ĐỂ DEBUG
    println("==================================================")
    println("RESULT COUNT: " + resultDF.count())
    resultDF.show(5, false)
    println("==================================================")

    // 6. Write to Data Warehouse
    val outputPath = "hdfs://namenode:9000/warehouse/reports/daily_gross_revenue"
    
    resultDF.write
      .mode(SaveMode.Append)
      .partitionBy("year", "month", "day") 
      .parquet(outputPath)

    // Đăng ký Table với Hive
    spark.sql(s"CREATE EXTERNAL TABLE IF NOT EXISTS reports.daily_gross_revenue (Make STRING, Model STRING, Category STRING, Sales DOUBLE, Revenue DOUBLE, LeftOver DOUBLE) PARTITIONED BY (year STRING, month STRING, day STRING) STORED AS PARQUET LOCATION '$outputPath'")
    
    // Đồng bộ hóa partition
    spark.sql("MSCK REPAIR TABLE reports.daily_gross_revenue")

    spark.stop()
  }
}