import React, { useState } from 'react';
import { Star } from 'lucide-react';

interface StarRatingBarProps {
  rating: number;
  onRatingChange?: (rating: number) => void;
  isReadOnly?: boolean;
  maxStars?: number;
  size?: 'sm' | 'md' | 'lg';
  showLabel?: boolean;
}

const SCORE_LABELS: Record<number, string> = {
  1: 'Deficiente',
  2: 'Regular',
  3: 'Bueno',
  4: 'Muy Bueno',
  5: 'Excelente',
};

export const StarRatingBar: React.FC<StarRatingBarProps> = ({
  rating,
  onRatingChange,
  isReadOnly = false,
  maxStars = 5,
  size = 'md',
  showLabel = true,
}) => {
  const [hoverRating, setHoverRating] = useState<number | null>(null);

  const starSizes = {
    sm: 'w-4 h-4',
    md: 'w-6 h-6',
    lg: 'w-8 h-8',
  };

  const currentScore = hoverRating !== null ? hoverRating : rating;

  return (
    <div className="flex flex-col items-center gap-1.5">
      <div className="flex items-center gap-1">
        {Array.from({ length: maxStars }, (_, index) => {
          const starNumber = index + 1;
          const isFilled = starNumber <= currentScore;

          return (
            <button
              key={starNumber}
              type="button"
              disabled={isReadOnly}
              onClick={() => onRatingChange && onRatingChange(starNumber)}
              onMouseEnter={() => !isReadOnly && setHoverRating(starNumber)}
              onMouseLeave={() => !isReadOnly && setHoverRating(null)}
              className={`p-1 transition-transform ${
                isReadOnly ? 'cursor-default' : 'cursor-pointer hover:scale-125 active:scale-95'
              }`}
              title={SCORE_LABELS[starNumber]}
            >
              <Star
                className={`${starSizes[size]} transition-colors ${
                  isFilled
                    ? 'text-amber-400 fill-amber-400 drop-shadow-xs'
                    : 'text-slate-300 dark:text-slate-600'
                }`}
              />
            </button>
          );
        })}
      </div>

      {showLabel && currentScore > 0 && (
        <span className="text-[11px] font-bold text-amber-600 dark:text-amber-400">
          {SCORE_LABELS[currentScore] || `${currentScore}/5`}
        </span>
      )}
    </div>
  );
};
