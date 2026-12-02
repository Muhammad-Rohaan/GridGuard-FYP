import pandas as pd
from flask import Flask, request, jsonify
from xgboost import XGBRegressor
import math

FEATURES = ["load", "hour", "load_1h_ago", "average_1h", "load_yesterday"]
H1 = pd.Timedelta(hours=1)

# ---- same cleaning and features as the 5-second training script ----
raw_df = pd.read_csv("data/Electric PowerLoad Data_CSVs/Residential/RESD5MIN_clean_dataset.csv")
raw_df = raw_df.rename(columns={"Time": "time", "Power (kW)": "load"})
raw_df["time"] = pd.to_datetime(raw_df["time"])
raw_df = raw_df.drop_duplicates("time").set_index("time")[["load"]].sort_index()
actual_series = raw_df["load"]

df = raw_df.resample("15min").mean()
df["hour"] = df.index.hour
df["load_1h_ago"] = df["load"].shift(4)
df["average_1h"] = df["load"].rolling(4).mean()
df["load_yesterday"] = df["load"].shift(92)
prediction_inputs = df.dropna()

model = XGBRegressor()
model.load_model("models/xgb_demand5sec.json")   # load ONCE at startup
predicted_series = pd.Series(
    model.predict(prediction_inputs[FEATURES]),
    index=prediction_inputs.index + H1,
)

app = Flask(__name__)

def to_dataset_time(now):
    """Map live time to the matching calendar time in the 2017 training data."""
    try:
        return now.replace(year=2017)
    except ValueError:                       # Feb 29 -> Feb 28
        return now.replace(year=2017, day=28)

def value_at(series, moment, step):
    """Interpolate between adjacent data points at the requested time."""
    before = moment.floor(step)
    after = before + pd.Timedelta(step)
    if before not in series.index or after not in series.index:
        return None

    progress = (moment - before) / pd.Timedelta(step)
    return float(series[before] + (series[after] - series[before]) * progress)

@app.get("/demand")
def demand():
    now = pd.Timestamp(request.args["time"])
    data_time = to_dataset_time(now)

    actual = value_at(actual_series, data_time, "5min")
    raw_load = request.args.get("loadKw")
    if raw_load is not None:
        try:
            actual = float(raw_load)
        except ValueError:
            return jsonify({"error": "loadKw must be a valid number."}), 400
        if not math.isfinite(actual) or actual < 0:
            return jsonify({"error": "loadKw must be a finite, non-negative number."}), 400

    pred_now = value_at(predicted_series, data_time, "15min")
    pred_next = value_at(predicted_series, data_time + H1, "15min")
    if actual is None or pred_now is None or pred_next is None:
        return jsonify({"error": "No actual or prediction samples cover the requested time."}), 503

    return jsonify({
        "time":        now.isoformat(),
        "actualKw":    round(actual, 2),
        "predictedKw": round(pred_now, 2),
        "forecastKw":  round(pred_next, 2),
        "forecastFor": (now + H1).isoformat(),
        "source":      "LIVE_SIMULATION + XGBOOST" if raw_load is not None else "SIMULATED",
    })

if __name__ == "__main__":
    app.run(port=8000)