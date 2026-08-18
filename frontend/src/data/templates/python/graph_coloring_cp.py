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
    data = json.load(sys.stdin)
    raw = data.get('vertices', [])
    vertices = []
    for v in raw:
        if isinstance(v, dict):
            vertices.append(v)
        else:
            vertices.append({'id': v})
    edges = data.get('edges', [])
    return vertices, edges


def solve_graph_coloring(vertices, edges, num_colors=None):
    if not vertices:
        return {'success': True, 'result': [], 'steps': []}

    variables = [v['id'] for v in vertices]
    if num_colors is None:
        num_colors = len(variables)

    adj = {v: [] for v in variables}
    for e in edges:
        # canonical edge keys: from/to (not source/target)
        src = e.get('from', e.get('source'))
        tgt = e.get('to', e.get('target'))
        if isinstance(src, dict):
            src = src['id']
        if isinstance(tgt, dict):
            tgt = tgt['id']
        if src in adj:
            adj[src].append(tgt)
        if tgt in adj:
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
            steps.append({
                'type': 'solution',
                'data': {'colors_used': len(set(assignment.values()))},
            })
            return True

        unassigned = [v for v in variables if v not in assignment]
        var = max(unassigned, key=lambda v: len([n for n in adj[v] if n not in assignment]))

        for color in range(1, num_colors + 1):
            if is_safe(var, color):
                assignment[var] = color
                steps.append({'type': 'assign', 'nodeId': var, 'data': {'color': color}})

                if backtrack(depth + 1):
                    return True

                del assignment[var]
                steps.append({'type': 'backtrack', 'nodeId': var, 'data': {'color': color}})

        return False

    solved = backtrack(0)
    return {
        'success': solved,
        'result': [{'vertex': v, 'color': assignment[v]} for v in variables if v in assignment],
        'steps': steps,
    }


if __name__ == '__main__':
    vertices, edges = load_graph()
    num_colors = int(sys.argv[1]) if len(sys.argv) > 1 else None
    result = solve_graph_coloring(vertices, edges, num_colors)
    print(json.dumps(result))
