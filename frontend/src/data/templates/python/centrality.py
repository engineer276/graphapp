import sys, json

d = json.loads(sys.stdin.read())
verts = d.get("vertices", [])
edges = d.get("edges", [])

deg = {v: 0 for v in verts}
for e in edges:
    deg[e["from"]] += 1
    deg[e["to"]] += 1

# Degree centrality: normalized by (n-1) when n > 1, else 0.
n = len(verts)
norm = (n - 1) if n > 1 else 1
scores = {v: (deg[v] / norm) if n > 1 else 0 for v in verts}
# integral normalization for clean JSON
scores = {v: (int(x) if isinstance(x, float) and x.is_integer() else x) for v, x in scores.items()}

mx = max(verts, key=lambda v: deg[v])

print(json.dumps({
    "scores": scores,
    "degrees": deg,
    "maxVertex": mx,
}))