import sys, json

d = json.loads(sys.stdin.read())
verts = d.get("vertices", [])
edges = d.get("edges", [])

adj = {v: set() for v in verts}
for e in edges:
    a, b = e["from"], e["to"]
    adj[a].add(b)
    adj[b].add(a)

# Bron-Kerbosch with pivot, deterministic order
def bron_kerbosch(r, p, x, cliques):
    if not p and not x:
        cliques.append(sorted(r))
        return
    # pivot = vertex with most neighbors inside p; ties -> smallest label (sorted => deterministic)
    pivot = max(sorted(p | x), key=lambda v: len(adj[v] & p)) if (p | x) else None
    for v in sorted(p - (adj[pivot] & p if pivot is not None else set())):
        bron_kerbosch(r | {v}, p & adj[v], x & adj[v], cliques)
        p.discard(v)
        x.add(v)

cliques = []
bron_kerbosch(set(), set(verts), set(), cliques)
max_clique = max(cliques, key=len) if cliques else []

print(json.dumps({
    "maxClique": max_clique,
    "size": len(max_clique),
    "path": max_clique,
    "allMaximalCliques": cliques,
}))
