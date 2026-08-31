import { describe, it, expect } from 'vitest';
import cytoscape from 'cytoscape';
import '../components/ExportToolbar';

describe('ExportToolbar', () => {
  it('registers the cytoscape-svg extension so exportSvg can call cy.svg()', () => {
    const cy = cytoscape({ headless: true, elements: [{ data: { id: 'a' } }] });
    expect(typeof cy.svg).toBe('function');
  });
});
