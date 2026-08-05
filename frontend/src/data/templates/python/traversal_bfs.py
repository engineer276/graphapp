import sys, json
from collections import deque

d = json.loads(sys.stdin.read())
verts = d.get("vertices", [])
edges = d.get("edges", [])
src = d.get("source") or (verts[0] if verts else None)

adj = {v: set() for v in verts}
for e in edges:
    adj[e["from"]].add(e["to"])
    adj[e["to"]].add(e["from"])

# BFS with alphabetically sorted neighbors for deterministic order
order = []
visited = set()
q = deque([src])
visited.add(src)
while q:
    u = q.popleft()
    order.append(u)
    for w in sorted(adj[u]):
        if w not in visited:
            visited.add(w)
            q.append(w)

levels = {}
for i, v in enumerate(order):
    levels[v] = i

print(json.dumps({
    "path": order,
    "order": order,
    "levels": levels,
    "source": src,
}))