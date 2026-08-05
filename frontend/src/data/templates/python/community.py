import sys, json

d = json.loads(sys.stdin.read())
verts = d.get("vertices", [])
edges = d.get("edges", [])

adj = {v: set() for v in verts}
for e in edges:
    adj[e["from"]].add(e["to"])
    adj[e["to"]].add(e["from"])

# Deterministic label propagation: iterate vertices in sorted order,
# adopt the most frequent neighbor label (ties -> smallest label).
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

communities = {}
for v, lbl in labels.items():
    communities.setdefault(lbl, []).append(v)

print(json.dumps({
    "labels": labels,
    "communities": communities,
    "numCommunities": len(communities),
}))
