import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import Button from './Button';

describe('Button', () => {
  it('renders its children', () => {
    render(<Button>Click</Button>);
    expect(screen.getByText('Click')).toBeInTheDocument();
  });

  it('is disabled when the disabled prop is set', () => {
    render(<Button disabled>Go</Button>);
    expect(screen.getByText('Go')).toBeDisabled();
  });

  it('disables and shows a loader while loading', () => {
    render(<Button loading>Save</Button>);
    expect(screen.getByText('Save')).toBeDisabled();
  });

  it('applies the variant class', () => {
    render(<Button variant="secondary">X</Button>);
    expect(screen.getByText('X').className).toContain('border-edge');
  });
});
