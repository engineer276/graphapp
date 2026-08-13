import sys, json
from collections import defaultdict

d = json.loads(sys.stdin.read())

# Normalize vertices: handle both string labels and {label:...} objects
raw_verts = d.get("vertices", [])
verts = [v.get("label", v) if isinstance(v, dict) else v for v in raw_verts]

# Normalize edges: handle both {from,to} and {source,target} shapes
raw_edges = d.get("edges", [])
edges = []
for e in raw_edges:
    u = e.get("from") or e.get("source")
    v = e.get("to") or e.get("target")
    edges.append((u, v))

must_link = d.get("mustLink", [])
cannot_link = d.get("cannotLink", [])

# Union-Find with path compression + union by rank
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

# Step 1: Process must-link constraints
for constraint in must_link:
    parts = constraint.split(",")
    u, v = parts[0].strip(), parts[1].strip()
    if u in parent and v in parent:
        union(u, v)

# Step 2: Build adjacency list (undirected)
adj = defaultdict(set)
for u, v in edges:
    if u in parent and v in parent:
        adj[u].add(v)
        adj[v].add(u)

# Step 3: Build cannot-link lookup (both directions)
cannot_set = set()
for c in cannot_link:
    parts = c.split(",")
    a, b = parts[0].strip(), parts[1].strip()
    cannot_set.add((a, b))
    cannot_set.add((b, a))

# Step 4: Propagate through edges, respecting cannot-links
changed = True
while changed:
    changed = False
    for u, v in edges:
        if find(u) != find(v) and (u, v) not in cannot_set:
            union(u, v)
            changed = True

# Build result
clusters = {}
for v in verts:
    clusters[v] = find(v)

print(json.dumps({
    "clusters": clusters,
    "numClusters": len(set(clusters.values())),
}))
