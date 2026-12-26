import pandas as pd
import psycopg2
from psycopg2.extras import execute_values

DB_CONFIG = {
    "host": "localhost",
    "port": 5432,
    "dbname": "GridGuard",
    "user": "postgres",
    "password": "0000"
}

conn = psycopg2.connect(**DB_CONFIG)

def connectDB() :
    cur = conn.cursor()
    return cur


def importLoadReadings():

    CSV_FILE = "data/Electric PowerLoad Data_CSVs/Residential/average_3year_power_5min.csv"
    AREA_CODE = "AREA-R1"

    cur = connectDB();

    # 1. Get area_id
    cur.execute("SELECT id FROM areas WHERE code = %s", (AREA_CODE,))
    
    area_id = cur.fetchone()[0] # index 0 because id is at idx 0;

    # 2. Read CSV and rename columns
    df = pd.read_csv(CSV_FILE)
    df = df.rename(columns={"Time": "recorded_at", "Power (kW)": "load_kw"})
    df["recorded_at"] = pd.to_datetime(df["recorded_at"])

    # 3. Replace old data for this area
    cur.execute("DELETE FROM load_readings WHERE area_id = %s", (area_id,))

    # 4. Insert new data
    data = [
        (area_id, row.recorded_at.to_pydatetime(), float(row.load_kw))
        for row in df.itertuples()
    ]

    execute_values(
        cur,
        "INSERT INTO load_readings (area_id, recorded_at, load_kw) VALUES %s",
        data,
        page_size=5000
    )

    conn.commit()
    cur.close()
    conn.close()
    print(f"Imported {len(data)} rows for {AREA_CODE}.")


# def importResidentialSub():
    


if __name__ == '__main__':
    importLoadReadings()