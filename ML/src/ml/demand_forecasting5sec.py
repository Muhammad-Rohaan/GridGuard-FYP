import os
import time
import pandas as pd
from xgboost import XGBRegressor

# ---------- 1. Load and clean the data ----------
df = pd.read_csv("data/Electric PowerLoad Data_CSVs/Residential/RESD5MIN_clean_dataset.csv")
df = df.rename(columns={"Time": "time", "Power (kW)": "load"})
df["time"] = pd.to_datetime(df["time"])
df = df.drop_duplicates("time")
df = df.set_index("time")[["load"]].sort_index()
actual = df["load"]                           # 5-minute readings
df = df.resample("15min").mean()              # 15-minute rows for the model

# ---------- 2. Feature engineering (same as the 1-hour file) ----------
df["hour"] = df.index.hour
df["load_1h_ago"] = df["load"].shift(4)
df["average_1h"] = df["load"].rolling(4).mean()
df["load_yesterday"] = df["load"].shift(92)
features = ["load", "hour", "load_1h_ago", "average_1h", "load_yesterday"]
inputs = df.dropna()

df["target"] = df["load"].shift(-4)
data = df.dropna()

# ---------- 3. Train the model once ----------
split = int(len(data) * 0.8)
train = data.iloc[:split - 4]
model = XGBRegressor(n_estimators=200, learning_rate=0.05, max_depth=4)
model.fit(train[features], train["target"])


# # ---------- 4. Predict all 15-minute points ----------
# # each prediction belongs to the time 1 hour after its input row
# predicted = pd.Series(model.predict(inputs[features]),
#                       index=inputs.index + pd.Timedelta(hours=1))


# def value_at(series, moment, step):
#     """Value at any second, on a straight line between two known points."""
#     before = moment.floor(step)
#     after = before + pd.Timedelta(step)
#     if before not in series.index or after not in series.index:
#         return None                           # no data for this time
#     part = (moment - before) / pd.Timedelta(step)     # 0 to 1
#     return round(float(series[before] + (series[after] - series[before]) * part), 2)


# # ---------- 5. Show new values every 5 seconds ----------
# print("Press Ctrl+C to stop")
# while True:
#     now = pd.Timestamp.now().floor("5s")
#     data_time = now.replace(year=2017)        # replay the same date and time from 2017

#     print(now.strftime("%H:%M:%S"),
#           "| actual:", value_at(actual, data_time, "5min"),
#           "| predicted:", value_at(predicted, data_time, "15min"),
#           "| 1 hour later:", value_at(predicted, data_time + pd.Timedelta(hours=1), "15min"),
#           flush=True)

#     time.sleep(5 - time.time() % 5)           # wait for the next 5-second mark
    
    
    

os.makedirs("models", exist_ok=True)
model.save_model("models/xgb_demand5sec.json")
print("Model saved.")
