#!/usr/bin/env python3
"""
Basic CSP Solver Template
Reads graph JSON from stdin, solves constraint satisfaction problem, outputs results.

Usage: echo '{"vertices":[...],"edges":[...]}' | python cp_solver.py
"""
import json
import sys


def load_graph():
    data = json.load(sys.stdin)
    raw = data.get('vertices', [])
    # object vertices {id,label} or bare strings
    vertices = []
    for v in raw:
        if isinstance(v, dict):
            vertices.append(v)
        else:
            vertices.append({'id': v})
    edges = data.get('edges', [])
    return vertices, edges


def extract_domains(vertices):
    domains = {}
    for v in vertices:
        vid = v['id']
        cd = v.get('constraintData', {})
        if 'domain' in cd:
            domains[vid] = cd['domain']
        else:
            domains[vid] = list(range(1, len(vertices) + 1))
    return domains


def extract_constraints(edges):
    constraints = []
    for e in edges:
        # canonical edge keys: from/to (not source/target)
        src = e.get('from', e.get('source'))
        tgt = e.get('to', e.get('target'))
        if isinstance(src, dict):
            src = src['id']
        if isinstance(tgt, dict):
            tgt = tgt['id']
        cd = e.get('constraintData', {})
        ctype = cd.get('type', 'all-diff')
        constraints.append((src, tgt, ctype))
    return constraints


def is_consistent(assignment, var, value, constraints):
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
    if not vertices:
        return {'success': True, 'result': [], 'steps': []}

    domains = extract_domains(vertices)
    constraints = extract_constraints(edges)
    variables = [v['id'] for v in vertices]
    assignment = {}
    steps = []

    def backtrack(depth):
        if len(assignment) == len(variables):
            steps.append({'type': 'solution', 'data': dict(assignment)})
            return True

        unassigned = [v for v in variables if v not in assignment]
        var = min(unassigned, key=lambda v: len(domains[v]))

        for value in domains[var]:
            assignment[var] = value
            steps.append({'type': 'assign', 'nodeId': var, 'data': {'value': value}})

            if is_consistent(assignment, var, value, constraints):
                if backtrack(depth + 1):
                    return True

            del assignment[var]
            steps.append({'type': 'backtrack', 'nodeId': var, 'data': {'value': value}})

        return False

    solved = backtrack(0)
    return {
        'success': solved,
        'result': [{'vertex': v, 'value': assignment[v]} for v in variables if v in assignment],
        'steps': steps,
    }


if __name__ == '__main__':
    vertices, edges = load_graph()
    result = solve_csp(vertices, edges)
    print(json.dumps(result))
