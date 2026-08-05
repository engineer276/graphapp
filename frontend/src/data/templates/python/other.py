import sys, json

def norm(w):
    if isinstance(w, float) and w.is_integer():
        return int(w)
    return w

d = json.loads(sys.stdin.read())
verts = d.get("vertices", [])
edges = d.get("edges", [])

# Generic graph statistics template ("Other" category).
deg = {v: 0 for v in verts}
total_w = 0
for e in edges:
    deg[e["from"]] += 1
    deg[e["to"]] += 1
    total_w += norm(e.get("weight", 1))

max_deg = max(deg.values()) if deg else 0
hubs = sorted([v for v, x in deg.items() if x == max_deg])

print(json.dumps({
    "vertexCount": len(verts),
    "edgeCount": len(edges),
    "degrees": deg,
    "maxDegree": max_deg,
    "hubs": hubs,
    "totalWeight": total_w,
}))
