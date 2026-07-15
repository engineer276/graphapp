import React from 'react';
import {
  Play, Pause, SkipBack, SkipForward, ChevronLeft, ChevronRight,   Timer, Sigma
} from 'lucide-react';

const PlaybackControlPanel = ({
  isPlaying,
  currentStep,
  totalSteps,
  onPlayPause,
  onPrev,
  onNext,
  onReset,
  onLast,
  executionTimeMs,
  complexity,
  traversalOrder = [],
  algorithmName,
  className = ''
}) => {
  const hasSteps = totalSteps > 0;
  const progress = hasSteps
    ? Math.round(((currentStep + 1) / totalSteps) * 100)
    : 0;

  return (
    <div className={`card ${className}`}>
      <div className="flex items-center justify-between mb-3">
        <h4 className="font-bold flex items-center gap-2">
          <Play className="w-4 h-4 text-primary-600" />
          Điều Khiển Phát (Playback)
        </h4>
        {algorithmName && (
          <span className="text-xs text-gray-500">{algorithmName}</span>
        )}
      </div>

      {/* Progress bar */}
      <div className="w-full h-2 bg-gray-200 rounded-full overflow-hidden mb-3">
        <div
          className="h-full bg-primary-600 transition-all duration-200"
          style={{ width: `${progress}%` }}
        />
      </div>

      {/* Controls */}
      <div className="flex items-center justify-center gap-2 mb-4">
        <button onClick={onReset} disabled={!hasSteps} className="btn-secondary w-9 h-9 flex items-center justify-center !p-0" title="Về đầu">
          <SkipBack className="w-4 h-4" />
        </button>
        <button onClick={onPrev} disabled={!hasSteps || currentStep <= 0} className="btn-secondary w-9 h-9 flex items-center justify-center !p-0" title="Bước trước">
          <ChevronLeft className="w-4 h-4" />
        </button>
        <button onClick={onPlayPause} disabled={!hasSteps} className="btn-primary w-11 h-11 flex items-center justify-center !p-0" title={isPlaying ? 'Tạm dừng' : 'Phát'}>
          {isPlaying ? <Pause className="w-5 h-5" /> : <Play className="w-5 h-5" />}
        </button>
        <button onClick={onNext} disabled={!hasSteps || currentStep >= totalSteps - 1} className="btn-secondary w-9 h-9 flex items-center justify-center !p-0" title="Bước sau">
          <ChevronRight className="w-4 h-4" />
        </button>
        <button onClick={onLast} disabled={!hasSteps} className="btn-secondary w-9 h-9 flex items-center justify-center !p-0" title="Về cuối">
          <SkipForward className="w-4 h-4" />
        </button>
      </div>

      {/* Stats */}
      <div className="grid grid-cols-2 gap-3">
        <div className="bg-gray-50 rounded-lg p-3 flex items-center gap-2">
          <Timer className="w-4 h-4 text-primary-600" />
          <div>
            <p className="text-xs text-gray-500">Thời gian</p>
            <p className="font-bold">{executionTimeMs != null ? `${executionTimeMs} ms` : 'N/A'}</p>
          </div>
        </div>
        <div className="bg-gray-50 rounded-lg p-3 flex items-center gap-2">
          <Sigma className="w-4 h-4 text-primary-600" />
          <div>
            <p className="text-xs text-gray-500">Độ phức tạp</p>
            <p className="font-bold text-sm">{complexity || 'N/A'}</p>
          </div>
        </div>
      </div>

      {/* Traversal order */}
      {traversalOrder.length > 0 && (
        <div className="mt-4">
          <p className="text-xs text-gray-500 mb-2">Thứ tự duyệt (Traversal Order)</p>
          <div className="flex gap-2 flex-wrap max-h-24 overflow-y-auto">
            {traversalOrder.map((node, i) => (
              <span
                key={i}
                className={`px-2 py-1 rounded text-xs font-medium ${
                  i <= currentStep
                    ? 'bg-primary-600 text-white'
                    : 'bg-gray-100 text-gray-600'
                }`}
              >
                {node}
              </span>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};

export default PlaybackControlPanel;
