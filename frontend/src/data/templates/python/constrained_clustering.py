import sys, json
from collections import defaultdict

d = json.loads(sys.stdin.read())

raw_verts = d.get("vertices", [])
verts = [v["id"] if isinstance(v, dict) else v for v in raw_verts]

raw_edges = d.get("edges", [])
edges = []
for e in raw_edges:
    u = e.get("from") or e.get("source")
    v = e.get("to") or e.get("target")
    edges.append((u, v))

must_link = d.get("mustLink", [])
cannot_link = d.get("cannotLink", [])

parent = {v: v for v in verts}
rank = {v: 0 for v in verts}

def find(x):
    if parent[x] != x:
        parent[x] = find(parent[x])
    return parent[x]

def union(x, y):
    rx, ry = find(x), find(y)
    if rx == ry:
        return
    if rank[rx] < rank[ry]:
        parent[rx] = ry
    elif rank[rx] > rank[ry]:
        parent[ry] = rx
    else:
        parent[ry] = rx
        rank[rx] += 1

for constraint in must_link:
    parts = constraint.split(",")
    u, v = parts[0].strip(), parts[1].strip()
    if u in parent and v in parent:
        union(u, v)

adj = defaultdict(set)
for u, v in edges:
    if u in parent and v in parent:
        adj[u].add(v)
        adj[v].add(u)

cannot_set = set()
for c in cannot_link:
    parts = c.split(",")
    a, b = parts[0].strip(), parts[1].strip()
    cannot_set.add((a, b))
    cannot_set.add((b, a))

changed = True
while changed:
    changed = False
    for u, v in edges:
        if u in parent and v in parent and find(u) != find(v) and (u, v) not in cannot_set:
            union(u, v)
            changed = True

print(json.dumps({
    "success": True,
    "result": [{"vertex": v, "cluster": find(v)} for v in sorted(verts)],
}))
