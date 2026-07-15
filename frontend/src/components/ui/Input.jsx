import clsx from 'clsx';
import { forwardRef } from 'react';

const Input = forwardRef(function Input(
  { label, id, name, error, className, rightAdornment, ...props },
  ref,
) {
  const inputId = id || name;
  return (
    <div className="w-full">
      {label && (
        <label htmlFor={inputId} className="block text-sm font-medium text-ink-soft mb-2">
          {label}
        </label>
      )}
      <div className="relative">
        <input
          id={inputId}
          name={name}
          ref={ref}
          className={clsx(
            'w-full px-3 py-2.5 bg-night-elevated text-ink placeholder:text-ink-muted',
            'border rounded-input outline-none transition-colors',
            'focus:ring-2 focus:ring-accent focus:border-accent',
            error ? 'border-danger focus:ring-danger' : 'border-edge',
            rightAdornment && 'pr-10',
            className,
          )}
          {...props}
        />
        {rightAdornment && (
          <div className="absolute inset-y-0 right-0 flex items-center pr-3">{rightAdornment}</div>
        )}
      </div>
      {error && <p className="mt-1.5 text-sm text-danger">{error}</p>}
    </div>
  );
});

export default Input;
