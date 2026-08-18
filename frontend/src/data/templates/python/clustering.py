import sys, json

d = json.loads(sys.stdin.read())
verts = [v["id"] if isinstance(v, dict) else v for v in d.get("vertices", [])]
edges = d.get("edges", [])

parent = {v: v for v in verts}
def find(x):
    while parent[x] != x:
        parent[x] = parent[parent[x]]
        x = parent[x]
    return x

for e in edges:
    a, b = e["from"], e["to"]
    if a not in parent or b not in parent:
        continue
    ra, rb = find(a), find(b)
    if ra != rb:
        parent[ra] = rb

print(json.dumps({
    "success": True,
    "result": [{"vertex": v, "cluster": find(v)} for v in sorted(verts)],
}))
