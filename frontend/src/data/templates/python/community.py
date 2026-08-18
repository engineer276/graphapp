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

labels = {v: v for v in verts}
for _ in range(10):
    changed = False
    for v in sorted(verts):
        if not adj[v]:
            continue
        cnt = {}
        for n in adj[v]:
            lbl = labels[n]
            cnt[lbl] = cnt.get(lbl, 0) + 1
        best = min(cnt, key=lambda l: (-cnt[l], l))
        if labels[v] != best:
            labels[v] = best
            changed = True
    if not changed:
        break

print(json.dumps({
    "success": True,
    "result": [{"vertex": v, "community": labels[v]} for v in sorted(verts)],
}))
