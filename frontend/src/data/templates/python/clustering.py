import sys, json

d = json.loads(sys.stdin.read())
verts = d.get("vertices", [])
edges = d.get("edges", [])

# Clustering via connected components (union-find): the simplest
# deterministic graph clustering. Vertices sorted for stable output.
parent = {v: v for v in verts}
def find(x):
    while parent[x] != x:
        parent[x] = parent[parent[x]]
        x = parent[x]
    return x

for e in edges:
    a, b = e["from"], e["to"]
    ra, rb = find(a), find(b)
    if ra != rb:
        parent[ra] = rb

clusters = {}
for v in sorted(verts):
    clusters.setdefault(find(v), []).append(v)

cluster_list = sorted(clusters.values(), key=lambda c: (-len(c), c[0]))

print(json.dumps({
    "clusters": cluster_list,
    "numClusters": len(cluster_list),
    "sizes": [len(c) for c in cluster_list],
}))
