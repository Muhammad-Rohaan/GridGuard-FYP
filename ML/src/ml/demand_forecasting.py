import os
import pandas as pd
import matplotlib.pyplot as plt
from xgboost import XGBRegressor
from sklearn.metrics import mean_absolute_error, r2_score

# ---------- 1. Load and clean the data ----------
df = pd.read_csv("data/Electric PowerLoad Data_CSVs/Residential/RESD5MIN_clean_dataset.csv")
df = df.rename(columns={"Time": "time", "Power (kW)": "load"})
df["time"] = pd.to_datetime(df["time"])
df = df.drop_duplicates("time")               # remove repeated rows
df = df.set_index("time")[["load"]]           # keep only the load column
df = df.sort_index()                          # oldest first
df = df.resample("15min").mean()              # one row every 15 minutes

# ---------- 2. Feature engineering ----------
# 1 row = 15 minutes, so 4 rows = 1 hour and 96 rows = 1 day
df["hour"] = df.index.hour                              # time of day
df["load_1h_ago"] = df["load"].shift(4)                 # load 1 hour ago
df["average_1h"] = df["load"].rolling(4).mean()         # average of last hour
df["load_yesterday"] = df["load"].shift(92)             # yesterday, at the time we predict
df["target"] = df["load"].shift(-4)                     # the answer: load 1 hour later

df = df.dropna()                              # remove rows with empty values
df.to_csv("forecast_features.csv")

# ---------- 3. Split: first 80% to train, last 20% to test ----------
features = ["load", "hour", "load_1h_ago", "average_1h", "load_yesterday"]

split = int(len(df) * 0.8)
train = df.iloc[:split - 4]     # skip 4 rows so training never sees test values
test = df.iloc[split:]

# ---------- 4. Train the model ----------
model = XGBRegressor(n_estimators=200, learning_rate=0.05, max_depth=4)
model.fit(train[features], train["target"])

""""

# ---------- 5. Check the result ----------
# prediction = model.predict(test[features])

# print("Average error in kW (lower is better)")
# print("XGBoost            :", round(mean_absolute_error(test["target"], prediction), 2))
# print("Guess: same as now :", round(mean_absolute_error(test["target"], test["load"]), 2))
# print("Guess: yesterday   :", round(mean_absolute_error(test["target"], test["load_yesterday"]), 2))
# print("R2 score (closer to 1 is better):", round(r2_score(test["target"], prediction), 3))

# # ---------- 6. Plot the first 7 days of the test data ----------
# week = 7 * 96
# plt.figure(figsize=(11, 4))
# plt.plot(test["target"].values[:week], label="Actual")
# plt.plot(prediction[:week], label="Predicted")
# plt.title("Load forecast, 1 hour ahead")
# plt.xlabel("Time (15-minute steps)")
# plt.ylabel("Load (kW)")
# plt.legend()
# plt.tight_layout()
# plt.savefig("forecast_plot.png")
# plt.show()

"""

os.makedirs("models", exist_ok=True)
model.save_model("models/xgb_demand.json")
print("Model saved.")

