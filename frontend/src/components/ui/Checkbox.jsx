import clsx from 'clsx';

export default function Checkbox({ label, id, className, ...props }) {
  return (
    <label
      htmlFor={id}
      className={clsx(
        'inline-flex items-center gap-2 cursor-pointer select-none text-sm text-ink-soft',
        className,
      )}
    >
      <input
        id={id}
        type="checkbox"
        className="h-4 w-4 rounded border-edge bg-night-elevated text-accent accent-accent focus:ring-2 focus:ring-accent focus:ring-offset-0"
        {...props}
      />
      {label}
    </label>
  );
}
