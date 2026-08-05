import sys, json

def norm(w):
    if isinstance(w, float) and w.is_integer():
        return int(w)
    return w

d = json.loads(sys.stdin.read())
verts = d.get("vertices", [])
edges = d.get("edges", [])

# Undirected edge list, normalized orientation (from < to) + weight
elist = []
for e in edges:
    a, b, w = e["from"], e["to"], norm(e.get("weight", 1))
    if a > b:
        a, b = b, a
    elist.append((w, a, b))

# Kruskal with union-find
parent = {v: v for v in verts}
def find(x):
    while parent[x] != x:
        parent[x] = parent[parent[x]]
        x = parent[x]
    return x

mst = []
total = 0
for w, a, b in sorted(elist):
    ra, rb = find(a), find(b)
    if ra != rb:
        parent[ra] = rb
        mst.append({"from": a, "to": b, "weight": w})
        total += w

print(json.dumps({
    "mst": mst,
    "edgesInMST": len(mst),
    "totalWeight": total,
}))