import React from 'react';
import {
  Play, Pause, SkipBack, SkipForward, ChevronLeft, ChevronRight, Gauge
} from 'lucide-react';

const SPEEDS = [0.5, 1, 2, 4];

const PlaybackControlPanel = ({
  isPlaying,
  currentStep,
  totalSteps,
  onPlayPause,
  onPrev,
  onNext,
  onReset,
  onLast,
  onSpeedChange,
  speed = 1,
  /* kept for backward compatibility with GraphViewer.jsx */
  _executionTimeMs,
  _complexity,
  _traversalOrder = [],
  _stepDescription,
  _algorithmName,
  className = ''
}) => {
  const hasSteps = totalSteps > 0;
  const progress = hasSteps
    ? Math.round(((currentStep + 1) / totalSteps) * 100)
    : 0;

  return (
    <div className={`bg-night-surface border border-edge backdrop-blur shadow-xl rounded-xl px-4 pt-2 pb-3 ${className}`}>
      {/* Thin progress bar */}
      <div className="w-full h-1 bg-night-elevated rounded-full overflow-hidden mb-2">
        <div
          className="h-full bg-accent transition-all duration-200"
          style={{ width: `${progress}%` }}
        />
      </div>

      {/* Compact single-row layout */}
      <div className="flex items-center justify-between gap-2">
        {/* Controls group */}
        <div className="flex items-center gap-1">
          <button onClick={onReset} disabled={!hasSteps}
            className="btn-secondary w-7 h-7 flex items-center justify-center !p-0 !min-w-0"
            title="Về đầu">
            <SkipBack className="w-3.5 h-3.5" />
          </button>
          <button onClick={onPrev} disabled={!hasSteps || currentStep <= 0}
            className="btn-secondary w-7 h-7 flex items-center justify-center !p-0 !min-w-0"
            title="Bước trước">
            <ChevronLeft className="w-3.5 h-3.5" />
          </button>
          <button onClick={onPlayPause} disabled={!hasSteps}
            className="btn-primary w-8 h-8 flex items-center justify-center !p-0 !min-w-0"
            title={isPlaying ? 'Tạm dừng' : 'Phát'}>
            {isPlaying ? <Pause className="w-4 h-4" /> : <Play className="w-4 h-4" />}
          </button>
          <button onClick={onNext} disabled={!hasSteps || currentStep >= totalSteps - 1}
            className="btn-secondary w-7 h-7 flex items-center justify-center !p-0 !min-w-0"
            title="Bước sau">
            <ChevronRight className="w-3.5 h-3.5" />
          </button>
          <button onClick={onLast} disabled={!hasSteps}
            className="btn-secondary w-7 h-7 flex items-center justify-center !p-0 !min-w-0"
            title="Về cuối">
            <SkipForward className="w-3.5 h-3.5" />
          </button>
        </div>

        {/* Step counter */}
        <span className="text-xs font-medium text-ink-soft whitespace-nowrap">
          {hasSteps
            ? `Bước ${currentStep + 1}/${totalSteps}`
            : 'Không có bước'}
        </span>

        {/* Speed control */}
        <div className="flex items-center gap-1">
          <Gauge className="w-3.5 h-3.5 text-ink-soft" />
          <input
            type="range"
            min="0"
            max={SPEEDS.length - 1}
            step="1"
            value={SPEEDS.indexOf(speed) === -1 ? 1 : SPEEDS.indexOf(speed)}
            onChange={(e) => onSpeedChange && onSpeedChange(SPEEDS[Number(e.target.value)])}
            className="w-16 accent-accent"
            title="Tốc độ phát"
          />
          <span className="text-xs text-ink-muted w-7">{speed}x</span>
        </div>
      </div>
    </div>
  );
};

export default PlaybackControlPanel;
