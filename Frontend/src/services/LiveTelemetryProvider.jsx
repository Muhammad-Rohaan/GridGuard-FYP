import { createContext, useContext, useEffect, useState } from 'react';
import {
  getSynchronizedLiveSnapshot,
  millisecondsUntilNextClockTick,
} from './liveData.js';

const LiveTelemetryContext = createContext(null);
const LIVE_POLL_INTERVAL_MS = 5000;
const HISTORY_LIMIT = 121;

// Identifies the current local hour so readings are fetched only when it changes.
function currentHourKey(now) {
  return `${now.getFullYear()}-${now.getMonth()}-${now.getDate()}-${now.getHours()}`;
}

// Loads and validates the current-hour readings used by both dashboard views.
async function fetchLiveReadings(signal) {
  const apiBase = import.meta.env.VITE_API_BASE_URL || '/api';
  const response = await fetch(`${apiBase}/live`, { credentials: 'include', signal });
  const contentType = response.headers.get('content-type') || '';
  const payload = contentType.includes('application/json')
    ? await response.json()
    : await response.text();

  if (!response.ok) {
    const message = typeof payload === 'string' ? payload : payload.message || payload.error;
    throw new Error(message || `Live data request failed (${response.status}).`);
  }
  if (!Array.isArray(payload)) {
    throw new Error('Live data response must be an array of load readings.');
  }

  return payload.sort((first, second) => first.recordedAt.localeCompare(second.recordedAt));
}

// Loads and validates the actual and predicted values for one live sample.
async function fetchDemandForecast(signal, loadKw, time) {
  const apiBase = import.meta.env.VITE_API_BASE_URL || '/api';
  const query = new URLSearchParams({ loadKw: String(loadKw), time });
  const response = await fetch(`${apiBase}/demand?${query}`, { credentials: 'include', signal });
  const contentType = response.headers.get('content-type') || '';
  const body = contentType.includes('application/json')
    ? await response.json()
    : await response.text();

  if (!response.ok) {
    const message = typeof body === 'string' ? body : body.message || body.error;
    throw new Error(message || `Demand forecast request failed (${response.status}).`);
  }

  const forecast = typeof body === 'string' ? JSON.parse(body) : body;
  if (
    !forecast
    || !Number.isFinite(forecast.actualKw)
    || !Number.isFinite(forecast.predictedKw)
    || !Number.isFinite(forecast.forecastKw)
    || !Number.isFinite(Date.parse(forecast.time))
    || !Number.isFinite(Date.parse(forecast.forecastFor))
  ) {
    throw new Error('Demand forecast response is missing valid values or timestamps.');
  }

  return forecast;
}

// Shares clock-synchronized readings, asset details, and chart history across routes.
export function LiveTelemetryProvider({ children }) {
  const [liveData, setLiveData] = useState(null);
  const [liveError, setLiveError] = useState('');
  const [history, setHistory] = useState([]);
  const [assetOverview, setAssetOverview] = useState(null);
  const [demandHistory, setDemandHistory] = useState([]);
  const [demandError, setDemandError] = useState('');

  useEffect(() => {
    let active = true;
    let timeout;
    let controller;
    let readings = [];
    let loadedHour;

    // Schedules the next update on the five-second clock boundary.
    const scheduleNextTick = () => {
      timeout = window.setTimeout(
        update,
        millisecondsUntilNextClockTick(Date.now(), LIVE_POLL_INTERVAL_MS),
      );
    };

    // Refreshes hourly data when needed, then publishes one synchronized sample.
    const update = async () => {
      if (!active) return;

      const requestHour = currentHourKey(new Date());
      if (requestHour !== loadedHour) {
        controller?.abort();
        controller = new AbortController();
        try {
          readings = await fetchLiveReadings(controller.signal);
          if (!active) return;
          if (requestHour !== currentHourKey(new Date())) {
            timeout = window.setTimeout(update, 0);
            return;
          }
          loadedHour = requestHour;
          setLiveError('');
        } catch (requestError) {
          if (!active || requestError.name === 'AbortError') return;
          setLiveError(requestError.message);
          scheduleNextTick();
          return;
        }
      }

      const now = new Date();
      if (currentHourKey(now) !== loadedHour) {
        timeout = window.setTimeout(update, 0);
        return;
      }

      if (readings.length === 0) {
        setLiveError('No load readings are available for the current hour.');
      } else {
        const firstReading = readings[0];
        if (firstReading?.area?.substation) {
          setAssetOverview({
            substation: firstReading.area.substation,
            area: firstReading.area,
          });
        }
        const snapshot = getSynchronizedLiveSnapshot(readings, now);
        const point = {
          timestamp: now.getTime(),
          simTime: snapshot.simTime,
          loadKw: snapshot.area.currentLoadKw,
        };
        setLiveData(snapshot);
        setHistory((previous) => [...previous, point].slice(-HISTORY_LIMIT));
        setLiveError('');
      }

      scheduleNextTick();
    };

    update();
    return () => {
      active = false;
      window.clearTimeout(timeout);
      controller?.abort();
    };
  }, []);

  useEffect(() => {
    const loadKw = liveData?.area?.currentLoadKw;
    const time = liveData?.simTime;
    if (!Number.isFinite(loadKw) || !time) return undefined;

    const controller = new AbortController();
    fetchDemandForecast(controller.signal, loadKw, time)
      .then((forecast) => {
        if (controller.signal.aborted) return;
        const point = {
          timestamp: Date.parse(forecast.time),
          actualKw: forecast.actualKw,
          predictedKw: forecast.predictedKw,
          source: forecast.source,
        };
        setDemandHistory((previous) => [...previous, point].slice(-HISTORY_LIMIT));
        setDemandError('');
      })
      .catch((requestError) => {
        if (controller.signal.aborted || requestError.name === 'AbortError') return;
        setDemandError(requestError.message);
      });

    return () => controller.abort();
  }, [liveData]);

  return (
    <LiveTelemetryContext.Provider value={{
      liveData,
      liveError,
      history,
      assetOverview,
      demandHistory,
      demandError,
    }}>
      {children}
    </LiveTelemetryContext.Provider>
  );
}

// Exposes the shared telemetry state to dashboard and substation components.
export function useLiveTelemetry() {
  const telemetry = useContext(LiveTelemetryContext);
  if (!telemetry) {
    throw new Error('useLiveTelemetry must be used within a LiveTelemetryProvider.');
  }
  return telemetry;
}
