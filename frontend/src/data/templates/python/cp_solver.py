#!/usr/bin/env python3
"""
Basic CSP Solver Template
Reads graph JSON from stdin, solves constraint satisfaction problem, outputs results.

Usage: echo '{"vertices":[...],"edges":[...]}' | python cp_solver.py
"""
import json
import sys
from collections import defaultdict


def load_graph():
    """Read graph JSON from stdin."""
    data = json.load(sys.stdin)
    vertices = data.get('vertices', [])
    edges = data.get('edges', [])
    return vertices, edges


def extract_domains(vertices):
    """Extract domains from vertex constraintData."""
    domains = {}
    for v in vertices:
        vid = v['id']
        cd = v.get('constraintData', {})
        if 'domain' in cd:
            domains[vid] = cd['domain']
        else:
            # Default: 1 to vertex count
            domains[vid] = list(range(1, len(vertices) + 1))
    return domains


def extract_constraints(edges):
    """Extract constraints from edge constraintData."""
    constraints = []
    for e in edges:
        src = e['source']['id'] if isinstance(e['source'], dict) else e['source']
        tgt = e['target']['id'] if isinstance(e['target'], dict) else e['target']
        cd = e.get('constraintData', {})
        ctype = cd.get('type', 'all-diff')
        constraints.append((src, tgt, ctype))
    return constraints


def is_consistent(assignment, var, value, constraints):
    """Check if assigning value to var is consistent with current assignment."""
    for src, tgt, ctype in constraints:
        neighbor = None
        if src == var:
            neighbor = tgt
        elif tgt == var:
            neighbor = src

        if neighbor is not None and neighbor in assignment:
            nval = assignment[neighbor]
            if ctype == 'all-diff' and value == nval:
                return False
            elif ctype == 'less-than' and value >= nval:
                return False
            elif ctype == 'greater-than' and value <= nval:
                return False
    return True


def solve_csp(vertices, edges):
    """Backtracking CSP solver with MRV heuristic."""
    domains = extract_domains(vertices)
    constraints = extract_constraints(edges)
    variables = [v['id'] for v in vertices]
    assignment = {}
    steps = []

    def backtrack(depth):
        if len(assignment) == len(variables):
            steps.append({'type': 'solution', 'assignment': dict(assignment)})
            return True

        # MRV: pick variable with smallest domain
        unassigned = [v for v in variables if v not in assignment]
        var = min(unassigned, key=lambda v: len([d for d in domains[v] if True]))

        for value in domains[var]:
            assignment[var] = value
            steps.append({'type': 'assign', 'variable': var, 'value': value, 'depth': depth})

            if is_consistent(assignment, var, value, constraints):
                if backtrack(depth + 1):
                    return True

            del assignment[var]
            steps.append({'type': 'backtrack', 'variable': var, 'value': value, 'depth': depth})

        return False

    solved = backtrack(0)
    return {
        'solved': solved,
        'assignment': assignment,
        'steps': steps,
        'variableCount': len(variables),
        'constraintCount': len(constraints)
    }


if __name__ == '__main__':
    vertices, edges = load_graph()
    result = solve_csp(vertices, edges)
    print(json.dumps(result, indent=2))
