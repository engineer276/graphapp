import sys, json

def norm(w):
    if isinstance(w, float) and w.is_integer():
        return int(w)
    return w

d = json.loads(sys.stdin.read())
verts = [v["id"] if isinstance(v, dict) else v for v in d.get("vertices", [])]
edges = d.get("edges", [])

elist = []
for e in edges:
    a, b, w = e["from"], e["to"], norm(e.get("weight", 1))
    if a > b:
        a, b = b, a
    elist.append((w, a, b))

parent = {v: v for v in verts}
def find(x):
    while parent[x] != x:
        parent[x] = parent[parent[x]]
        x = parent[x]
    return x

mst = []
total = 0
for w, a, b in sorted(elist):
    if a not in parent or b not in parent:
        continue
    ra, rb = find(a), find(b)
    if ra != rb:
        parent[ra] = rb
        mst.append({"from": a, "to": b, "weight": w})
        total += w

print(json.dumps({
    "success": True,
    "edges": mst,
    "totalWeight": total,
    "statistics": {"edgesInMST": len(mst)},
}))
