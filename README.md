# End-to-End Batch ETL Data Pipeline: Sales & Inventory Analytics

## 📌 Project Overview

This project demonstrates a fully containerized, end-to-end **batch data pipeline** for e-commerce analytics.

The pipeline extracts raw data (orders, products, inventory) from MySQL, processes it using **Apache Spark (Scala)**, and loads curated data into a **Hadoop/Hive Data Warehouse**.

The final dataset is visualized through **Apache Superset dashboards**, enabling business insights such as revenue tracking and inventory monitoring.

---

## 🛠️ Architecture & Tech Stack

* **Language:** Scala, SQL
* **Data Processing:** Apache Spark (Spark SQL, DataFrame API)
* **Storage:** Hadoop Distributed File System (HDFS)
* **Data Warehouse:** Apache Hive
* **Visualization:** Apache Superset
* **Containerization:** Docker, Docker Compose
* **Build Tool:** SBT (Simple Build Tool)

---

## 🔄 Data Pipeline Flow

### 1. Ingestion (Extract)

* Raw mock data is generated and stored in **MySQL**
* Data is ingested into **HDFS Data Lake (`/datalake`)** in **Parquet format**

**Tables:**
* `users`
* `orders`
* `order_detail`
* `products`
* `inventory`

---

### 2. Processing (Transform)

A Spark (Scala) job performs:

* Reads Parquet data from HDFS
* Filters data using **Execution Date (logical date)**
* Performs **LEFT JOIN** across multiple tables
* Handles missing values using `coalesce`
* Aggregates data to compute:

  * Total Sales
  * Gross Revenue
  * Remaining Inventory (LeftOver)

---

### 3. Storage (Load)

* Writes processed data to:

```
/warehouse/reports/daily_gross_revenue
```

* Uses **Dynamic Partitioning**:

```
year=YYYY/month=MM/day=DD
```

* Registers as an **external table in Hive Metastore**

* Synchronizes partitions using:

```sql
MSCK REPAIR TABLE reports.daily_gross_revenue;
```

---

### 4. Visualization

* **Apache Superset** connects to **HiveServer2**
* Builds dashboards for:

  * Revenue analysis
  * Inventory tracking
  * Sales trends

---

## 🚀 Key Features & Highlights

### ✅ Robust Data Quality

* Uses `LEFT JOIN` instead of `INNER JOIN` to avoid data loss
* Applies `coalesce` to handle null values safely

### ⚡ Optimized Storage

* Parquet format with partitioning improves query performance in Hive

### 📦 Scalable Architecture

* Distributed processing with Spark
* Storage on HDFS

### 🐳 Fully Dockerized Environment

Simulates a real-world data platform:

* Hadoop (NameNode, DataNode)
* Spark (Master, Worker)
* Hive (Metastore, Server)
* YARN (ResourceManager)

---

## 💻 How to Run the Project

### 1. Start the Docker Cluster

Make sure Docker is running:

```bash
docker-compose up -d
```

---

### 2. Build the Spark Application

Package the Scala project into a JAR file:

```bash
sbt clean assembly
```

---

### 3. Submit the Spark Job

Run the ETL job inside the Spark container:

```bash
docker exec -it spark-master /opt/spark/bin/spark-submit \
  --master spark://spark-master:7077 \
  --class Transformation \
  --conf "spark.hadoop.hive.exec.dynamic.partition.mode=nonstrict" \
  /opt/spark/data/sparketl.jar \
  --executionDate 2026-04-05
```

---

### 4. Verify Data in Hive (Beeline)

```bash
docker exec -it hive-server beeline -u jdbc:hive2://localhost:10000
```

Run query:

```sql
SELECT * FROM reports.daily_gross_revenue;
```

---

## 📊 Sample Output

* Daily revenue per product/category
* Inventory remaining after sales
* Partitioned dataset for efficient querying

---

## 📎 Notes

* Ensure MySQL data is available before running the pipeline
* Execution date must match available data
* Run partition repair after each load

---
