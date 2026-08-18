import sys, json

def norm(w):
    if isinstance(w, float) and w.is_integer():
        return int(w)
    return w

d = json.loads(sys.stdin.read())
verts = [v["id"] if isinstance(v, dict) else v for v in d.get("vertices", [])]
edges = d.get("edges", [])

deg = {v: 0 for v in verts}
total_w = 0
for e in edges:
    if e["from"] in deg:
        deg[e["from"]] += 1
    if e["to"] in deg:
        deg[e["to"]] += 1
    total_w += norm(e.get("weight", 1))

max_deg = max(deg.values()) if deg else 0
hubs = sorted([v for v, x in deg.items() if x == max_deg])

raw = {
    "vertexCount": len(verts),
    "edgeCount": len(edges),
    "degrees": deg,
    "maxDegree": max_deg,
    "hubs": hubs,
    "totalWeight": total_w,
}

print(json.dumps({
    "success": True,
    "result": raw,
}))
