import { Star } from 'lucide-react';

interface StarRatingInputProps {
  rating: number;
  onChange: (rating: number) => void;
  size?: number;
  disabled?: boolean;
}

export function StarRatingInput({ rating, onChange, size = 32, disabled = false }: StarRatingInputProps) {
  return (
    <div className="flex gap-1" role="radiogroup" aria-label="Avaliacao em estrelas">
      {[1, 2, 3, 4, 5].map((starValue) => (
        <button
          key={starValue}
          type="button"
          role="radio"
          aria-checked={rating === starValue}
          aria-label={`${starValue} estrela${starValue > 1 ? 's' : ''}`}
          disabled={disabled}
          onClick={() => onChange(starValue)}
          className="transition-transform hover:scale-110 focus:outline-none focus:ring-2 focus:ring-indigo-500 focus:ring-offset-2 rounded-sm disabled:cursor-not-allowed"
        >
          <Star
            size={size}
            className={`transition-colors ${
              starValue <= rating
                ? 'fill-amber-500 text-amber-500'
                : 'text-gray-200'
            }`}
          />
        </button>
      ))}
    </div>
  );
}
