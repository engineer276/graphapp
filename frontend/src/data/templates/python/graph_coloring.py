import sys, json

d = json.loads(sys.stdin.read())
verts = d.get("vertices", [])
edges = d.get("edges", [])

adj = {v: set() for v in verts}
for e in edges:
    adj[e["from"]].add(e["to"])
    adj[e["to"]].add(e["from"])

# Greedy coloring: process vertices in input order, pick lowest unused color
colors = {}
for v in verts:
    used = {colors[n] for n in adj[v] if n in colors}
    c = 0
    while c in used:
        c += 1
    colors[v] = c

print(json.dumps({
    "colors": colors,
    "numColors": len(set(colors.values())) if colors else 0,
}))
