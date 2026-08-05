import sys, json

def norm(w):
    if isinstance(w, float) and w.is_integer():
        return int(w)
    return w

d = json.loads(sys.stdin.read())
verts = d.get("vertices", [])
edges = d.get("edges", [])
src = d.get("source") or (verts[0] if verts else None)
tgt = d.get("target")

adj = {}
for e in edges:
    a, b, w = e["from"], e["to"], norm(e.get("weight", 1))
    adj.setdefault(a, {})[b] = w
    adj.setdefault(b, {})[a] = w

INF = float('inf')
dist = {v: INF for v in verts}
prev = {}
dist[src] = 0
unvisited = set(verts)
while unvisited:
    u = min(unvisited, key=lambda v: (dist[v], v))
    if dist[u] == INF:
        break
    unvisited.discard(u)
    for w, wgt in adj.get(u, {}).items():
        nd = dist[u] + wgt
        if nd < dist[w]:
            dist[w] = nd
            prev[w] = u

if tgt and tgt in dist and dist[tgt] != INF:
    end = tgt
else:
    reachable = {v for v in verts if dist[v] != INF}
    end = max(reachable, key=lambda v: (dist[v], v)) if reachable else src

path = []
if dist[end] != INF:
    cur = end
    while cur != src:
        path.append(cur)
        cur = prev.get(cur)
        if cur is None:
            path = []
            break
    if path:
        path.append(src)
        path.reverse()

total = dist[end] if dist[end] != INF else 0
print(json.dumps({
    "distances": {v: dist[v] if dist[v] != INF else -1 for v in verts},
    "path": path,
    "source": src,
    "target": tgt,
    "totalWeight": total,
}))