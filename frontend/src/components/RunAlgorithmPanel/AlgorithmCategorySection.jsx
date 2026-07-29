import React from 'react';
import { ChevronRight } from 'lucide-react';
import ComplexityBadge from '../ComplexityBadge';

const AlgorithmCategorySection = ({ category, icon: Icon, algorithms, selectedSlug, onSelect }) => {
  return (
    <div className="border border-gray-200 rounded-lg overflow-hidden">
      <div className="flex items-center gap-2 px-3 py-2 bg-gray-50 border-b border-gray-200">
        <Icon className="w-4 h-4 text-gray-600" />
        <span className="text-sm font-semibold text-gray-700">{category}</span>
        <span className="ml-auto text-xs text-gray-400">{algorithms.length}</span>
      </div>
      <div className="divide-y divide-gray-100">
        {algorithms.map((algo) => (
          <button
            key={algo.slug}
            onClick={() => onSelect(algo.slug)}
            className={`w-full text-left px-3 py-2 text-sm transition-colors flex items-center gap-2 ${
              selectedSlug === algo.slug
                ? 'bg-blue-50 text-blue-700 font-medium'
                : 'text-gray-600 hover:bg-gray-50'
            }`}
          >
            <ChevronRight className={`w-3.5 h-3.5 flex-shrink-0 ${
              selectedSlug === algo.slug ? 'text-blue-500' : 'text-gray-300'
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
