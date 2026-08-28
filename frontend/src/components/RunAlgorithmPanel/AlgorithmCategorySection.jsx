import React from 'react';
import { ChevronRight } from 'lucide-react';
import ComplexityBadge from '../ComplexityBadge';

const AlgorithmCategorySection = ({ category, icon: Icon, algorithms, selectedSlug, onSelect }) => {
  return (
    <div className="border border-edge rounded-lg overflow-hidden">
      <div className="flex items-center gap-2 px-3 py-2 bg-night-elevated border-b border-edge">
        <Icon className="w-4 h-4 text-ink-soft" />
        <span className="text-sm font-semibold text-ink-soft">{category}</span>
        <span className="ml-auto text-xs text-ink-muted">{algorithms.length}</span>
      </div>
      <div className="divide-y divide-edge">
        {algorithms.map((algo) => (
          <button
            key={algo.slug}
            onClick={() => onSelect(algo.slug)}
            className={`w-full text-left px-3 py-2 text-sm transition-colors flex items-center gap-2 ${
              selectedSlug === algo.slug
              ? 'bg-accent/10 text-accent font-medium'
              : 'text-ink-soft hover:bg-night-elevated'
            }`}
          >
            <ChevronRight className={`w-3.5 h-3.5 flex-shrink-0 ${
              selectedSlug === algo.slug ? 'text-accent' : 'text-ink-muted'
            }`} />
            <span className="flex-1">{algo.name || algo.slug}</span>
            <span className="flex items-center gap-1 ml-auto">
              <ComplexityBadge value={algo.timeComplexity} />
              <ComplexityBadge value={algo.spaceComplexity} />
            </span>
          </button>
        ))}
      </div>
    </div>
  );
};

export default AlgorithmCategorySection;
