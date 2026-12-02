import { useState } from 'react';

const CHART_WIDTH = 760;
const CHART_HEIGHT = 270;
const PLOT_LEFT = 58;
const PLOT_RIGHT = 744;
const PLOT_TOP = 18;
const PLOT_BOTTOM = 222;
const TIME_RANGES = [
  { label: '1 min', milliseconds: 60_000 },
  { label: '5 min', milliseconds: 300_000 },
  { label: '10 min', milliseconds: 600_000 },
];

function formatLoad(value) {
  return `${value.toFixed(2)} kW`;
}

function formatTime(timestamp) {
  return new Date(timestamp).toLocaleTimeString([], {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
  });
}

// Displays actual and model-predicted values sampled every five seconds.
export default function DemandForecastChart({ history }) {
  const [range, setRange] = useState(TIME_RANGES[1]);
  const [selectedIndex, setSelectedIndex] = useState(null);
  const latestTime = history.at(-1)?.timestamp ?? Date.now();
  const visibleHistory = history.filter(
    (point) => point.timestamp >= latestTime - range.milliseconds,
  );
  const selectedPoint = visibleHistory[
    selectedIndex === null
      ? visibleHistory.length - 1
      : Math.min(selectedIndex, visibleHistory.length - 1)
  ];
  const loads = visibleHistory.flatMap((point) => [point.actualKw, point.predictedKw]);
  const dataMin = loads.length ? Math.min(...loads) : 0;
  const dataMax = loads.length ? Math.max(...loads) : 1;
  const padding = Math.max((dataMax - dataMin) * 0.15, Math.abs(dataMax) * 0.01, 0.1);
  const minLoad = Math.max(0, dataMin - padding);
  const maxLoad = dataMax + padding;
  const firstTime = visibleHistory[0]?.timestamp ?? latestTime;
  const lastTime = visibleHistory.at(-1)?.timestamp ?? latestTime;
  const xFor = (timestamp) => lastTime <= firstTime
    ? (PLOT_LEFT + PLOT_RIGHT) / 2
    : PLOT_LEFT + ((timestamp - firstTime) / (lastTime - firstTime)) * (PLOT_RIGHT - PLOT_LEFT);
  const yFor = (load) => PLOT_BOTTOM
    - ((load - minLoad) / (maxLoad - minLoad)) * (PLOT_BOTTOM - PLOT_TOP);
  const actualPath = visibleHistory.map((point, index) => (
    `${index === 0 ? 'M' : 'L'} ${xFor(point.timestamp)} ${yFor(point.actualKw)}`
  )).join(' ');
  const predictionPath = visibleHistory.map((point, index) => (
    `${index === 0 ? 'M' : 'L'} ${xFor(point.timestamp)} ${yFor(point.predictedKw)}`
  )).join(' ');
  const selectedX = selectedPoint ? xFor(selectedPoint.timestamp) : null;
  const selectedY = selectedPoint
    ? Math.min(yFor(selectedPoint.actualKw), yFor(selectedPoint.predictedKw))
    : null;
  const tooltipX = selectedX === null
    ? 0
    : Math.max(PLOT_LEFT, Math.min(PLOT_RIGHT - 132, selectedX - 66));
  const tooltipY = selectedY === null ? 0 : Math.max(PLOT_TOP, selectedY - 61);

  const selectFromPointer = (event) => {
    if (visibleHistory.length < 2) return;
    const bounds = event.currentTarget.getBoundingClientRect();
    const pointerX = ((event.clientX - bounds.left) / bounds.width) * CHART_WIDTH;
    const pointerY = ((event.clientY - bounds.top) / bounds.height) * CHART_HEIGHT;
    let nearestIndex = 0;
    let nearestDistance = Infinity;

    visibleHistory.forEach((point, index) => {
      const x = xFor(point.timestamp);
      const actualDistance = Math.hypot(pointerX - x, pointerY - yFor(point.actualKw));
      const predictionDistance = Math.hypot(pointerX - x, pointerY - yFor(point.predictedKw));
      const distance = Math.min(actualDistance, predictionDistance);
      if (distance < nearestDistance) {
        nearestDistance = distance;
        nearestIndex = index;
      }
    });

    setSelectedIndex(nearestIndex);
  };

  const moveSelection = (event) => {
    if (event.key !== 'ArrowLeft' && event.key !== 'ArrowRight') return;
    event.preventDefault();
    const currentIndex = selectedIndex ?? visibleHistory.length - 1;
    const direction = event.key === 'ArrowLeft' ? -1 : 1;
    setSelectedIndex(Math.max(0, Math.min(visibleHistory.length - 1, currentIndex + direction)));
  };

  return (
    <section className="demand-forecast-card" aria-labelledby="demand-forecast-title">
      <div className="demand-forecast-heading">
        <div>
          <p className="eyebrow">AI FORECAST · 5-SECOND UPDATES</p>
          <h2 id="demand-forecast-title">Live demand prediction</h2>
          <p className="demand-forecast-description">
            Actual load compared with the model prediction at the same time.
          </p>
        </div>
        {selectedPoint?.source && (
          <span className="forecast-source">Source: Live simulation + model</span>
        )}
        <div className="chart-range-controls" role="group" aria-label="Prediction chart time range">
          {TIME_RANGES.map((option) => (
            <button
              key={option.label}
              type="button"
              className={range.label === option.label ? 'is-selected' : ''}
              aria-pressed={range.label === option.label}
              onClick={() => {
                setRange(option);
                setSelectedIndex(null);
              }}
            >
              {option.label}
            </button>
          ))}
        </div>
      </div>

      {selectedPoint && (
        <div className="forecast-metrics" aria-live="polite">
          <div className="forecast-metric forecast-metric-actual">
            <span>Actual load</span>
            <strong>{formatLoad(selectedPoint.actualKw)}</strong>
            <small>{formatTime(selectedPoint.timestamp)}</small>
          </div>
          <div className="forecast-metric forecast-metric-predicted">
            <span>Predicted load</span>
            <strong>{formatLoad(selectedPoint.predictedKw)}</strong>
            <small>For {formatTime(selectedPoint.timestamp)}</small>
          </div>
        </div>
      )}

      <div className="forecast-legend" aria-label="Chart series">
        <span><i className="forecast-legend-actual" />Actual</span>
        <span><i className="forecast-legend-predicted" />Predicted</span>
      </div>

      <div className="demand-forecast-plot">
        <svg
          viewBox={`0 0 ${CHART_WIDTH} ${CHART_HEIGHT}`}
          role="group"
          aria-label="Interactive actual and predicted demand chart sampled every five seconds. Use left and right arrow keys to inspect readings."
          tabIndex={0}
          onPointerMove={selectFromPointer}
          onPointerLeave={() => setSelectedIndex(null)}
          onKeyDown={moveSelection}
        >
          {[0, 1, 2, 3].map((step) => {
            const y = PLOT_TOP + (step / 3) * (PLOT_BOTTOM - PLOT_TOP);
            const load = maxLoad - (step / 3) * (maxLoad - minLoad);
            return (
              <g key={step}>
                <line x1={PLOT_LEFT} x2={PLOT_RIGHT} y1={y} y2={y} className="chart-grid-line" />
                <text x={PLOT_LEFT - 9} y={y + 4} textAnchor="end" className="chart-axis-label">
                  {load.toFixed(0)}
                </text>
              </g>
            );
          })}
          {actualPath && <path d={actualPath} className="forecast-actual-line" />}
          {predictionPath && <path d={predictionPath} className="forecast-prediction-line" />}
          {visibleHistory.map((point, index) => (
            <g key={`${point.timestamp}-${index}`}>
              <circle
                cx={xFor(point.timestamp)}
                cy={yFor(point.actualKw)}
                r={selectedPoint === point ? 3.5 : 1.8}
                className="forecast-actual-point"
              />
              <circle
                cx={xFor(point.timestamp)}
                cy={yFor(point.predictedKw)}
                r={selectedPoint === point ? 3.5 : 1.8}
                className="forecast-prediction-point"
              />
            </g>
          ))}
          {selectedPoint && (
            <>
              <line
                x1={selectedX}
                x2={selectedX}
                y1={PLOT_TOP}
                y2={PLOT_BOTTOM}
                className="chart-crosshair"
              />
              <g className="forecast-tooltip" pointerEvents="none">
                <rect x={tooltipX} y={tooltipY} width="132" height="53" rx="5" />
                <text x={tooltipX + 8} y={tooltipY + 15} className="forecast-tooltip-actual">
                  Actual {formatLoad(selectedPoint.actualKw)}
                </text>
                <text x={tooltipX + 8} y={tooltipY + 30} className="forecast-tooltip-predicted">
                  Predicted {formatLoad(selectedPoint.predictedKw)}
                </text>
                <text x={tooltipX + 8} y={tooltipY + 45} className="chart-tooltip-time">
                  {formatTime(selectedPoint.timestamp)}
                </text>
              </g>
            </>
          )}
          <text x={PLOT_LEFT} y="253" className="chart-axis-label">
            {visibleHistory.length ? formatTime(firstTime) : 'Waiting for 5-second samples'}
          </text>
          <text x={PLOT_RIGHT} y="253" textAnchor="end" className="chart-axis-label">
            {visibleHistory.length ? formatTime(lastTime) : ''}
          </text>
        </svg>
        {!visibleHistory.length && (
          <p className="chart-empty-state">Waiting for actual and predicted readings…</p>
        )}
      </div>
    </section>
  );
}
