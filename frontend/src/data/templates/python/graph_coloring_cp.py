#!/usr/bin/env python3
"""
Graph Coloring as CSP Template
Models graph coloring: variables = vertices, domain = colors, 
constraints = adjacent vertices must have different colors.

Usage: echo '{"vertices":[...],"edges":[...]}' | python graph_coloring_cp.py
"""
import json
import sys


def load_graph():
    """Read graph JSON from stdin."""
    data = json.load(sys.stdin)
    vertices = data.get('vertices', [])
    edges = data.get('edges', [])
    return vertices, edges


def solve_graph_coloring(vertices, edges, num_colors=None):
    """Solve graph coloring as CSP using backtracking."""
    variables = [v['id'] for v in vertices]
    if num_colors is None:
        num_colors = len(variables)  # Worst case: each vertex gets unique color

    # Build adjacency list
    adj = {v: [] for v in variables}
    for e in edges:
        src = e['source']['id'] if isinstance(e['source'], dict) else e['source']
        tgt = e['target']['id'] if isinstance(e['target'], dict) else e['target']
        adj[src].append(tgt)
        adj[tgt].append(src)

    assignment = {}
    steps = []

    def is_safe(var, color):
        for neighbor in adj[var]:
            if neighbor in assignment and assignment[neighbor] == color:
                return False
        return True

    def backtrack(depth):
        if len(assignment) == len(variables):
            steps.append({'type': 'solution', 'assignment': dict(assignment), 'colors_used': len(set(assignment.values()))})
            return True

        # Pick unassigned vertex with most constraints (most neighbors)
        unassigned = [v for v in variables if v not in assignment]
        var = max(unassigned, key=lambda v: len([n for n in adj[v] if n not in assignment]))

        for color in range(1, num_colors + 1):
            if is_safe(var, color):
                assignment[var] = color
                steps.append({'type': 'assign', 'variable': var, 'color': color, 'depth': depth})

                if backtrack(depth + 1):
                    return True

                del assignment[var]
                steps.append({'type': 'backtrack', 'variable': var, 'color': color, 'depth': depth})

        return False

    solved = backtrack(0)
    return {
        'solved': solved,
        'assignment': assignment,
        'chromatic_number': len(set(assignment.values())) if solved else None,
        'steps': steps,
        'variableCount': len(variables),
        'constraintCount': len(edges)
    }


if __name__ == '__main__':
    vertices, edges = load_graph()
    num_colors = int(sys.argv[1]) if len(sys.argv) > 1 else None
    result = solve_graph_coloring(vertices, edges, num_colors)
    print(json.dumps(result, indent=2))
