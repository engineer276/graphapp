import sys, json

d = json.loads(sys.stdin.read())
verts = [v["id"] if isinstance(v, dict) else v for v in d.get("vertices", [])]
edges = d.get("edges", [])

deg = {v: 0 for v in verts}
for e in edges:
    if e["from"] in deg:
        deg[e["from"]] += 1
    if e["to"] in deg:
        deg[e["to"]] += 1

n = len(verts)
norm = (n - 1) if n > 1 else 1
ranked = sorted(verts, key=lambda v: (-deg[v], v))
result = []
for i, v in enumerate(ranked):
    score = (deg[v] / norm) if n > 1 else 0
    if isinstance(score, float) and score.is_integer():
        score = int(score)
    result.append({"vertex": v, "score": score, "rank": i + 1})

print(json.dumps({
    "success": True,
    "result": result,
}))
