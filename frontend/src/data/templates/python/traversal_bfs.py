import sys, json
from collections import deque

d = json.loads(sys.stdin.read())
verts = [v["id"] if isinstance(v, dict) else v for v in d.get("vertices", [])]
edges = d.get("edges", [])
src = d.get("source") or (verts[0] if verts else None)

if not verts or src is None:
    print(json.dumps({"success": True, "path": []}))
    sys.exit(0)

adj = {v: set() for v in verts}
for e in edges:
    a, b = e["from"], e["to"]
    if a in adj:
        adj[a].add(b)
    if b in adj:
        adj[b].add(a)

order = []
visited = set()
q = deque([src])
visited.add(src)
while q:
    u = q.popleft()
    order.append(u)
    for w in sorted(adj.get(u, [])):
        if w not in visited:
            visited.add(w)
            q.append(w)

print(json.dumps({
    "success": True,
    "path": order,
}))
