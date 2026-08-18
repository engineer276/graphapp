import sys, json

d = json.loads(sys.stdin.read())
verts = [v["id"] if isinstance(v, dict) else v for v in d.get("vertices", [])]
edges = d.get("edges", [])

adj = {v: set() for v in verts}
for e in edges:
    a, b = e["from"], e["to"]
    if a in adj:
        adj[a].add(b)
    if b in adj:
        adj[b].add(a)

colors = {}
steps = []
for v in verts:
    used = {colors[n] for n in adj[v] if n in colors}
    c = 0
    while c in used:
        c += 1
    colors[v] = c
    steps.append({"type": "color", "nodeId": v, "data": {"color": c}})

print(json.dumps({
    "success": True,
    "result": [{"vertex": v, "color": colors[v]} for v in verts],
    "steps": steps,
}))
