#include <bits/stdc++.h>
using namespace std;

// hand-rolled JSON: sandbox images (gcc:13) ship no JSON library
struct J {
    enum T { NUL, B, NUM, STR, ARR, OBJ } t = NUL;
    bool b = false;
    double n = 0;
    string s;
    vector<J> a;
    vector<pair<string, J>> o;
    const J* get(const string& k) const {
        for (auto& p : o) if (p.first == k) return &p.second;
        return nullptr;
    }
    string str() const { return t == STR ? s : ""; }
    double num() const { return t == NUM ? n : 0; }
};
struct P {
    const string& s; size_t i = 0;
    P(const string& s) : s(s) {}
    void ws() { while (i < s.size() && isspace((unsigned char)s[i])) i++; }
    string str() {
        ws(); i++;
        string r;
        while (i < s.size() && s[i] != '"') {
            char c = s[i++];
            if (c == '\\' && i < s.size()) {
                char e = s[i++];
                switch (e) {
                    case 'n': r += '\n'; break;
                    case 't': r += '\t'; break;
                    case 'r': r += '\r'; break;
                    case 'b': r += '\b'; break;
                    case 'f': r += '\f'; break;
                    case 'u': r += (char)stoi(s.substr(i, 4), nullptr, 16); i += 4; break;
                    default: r += e;
                }
            } else r += c;
        }
        i++;
        return r;
    }
    double num() {
        ws();
        size_t st = i;
        while (i < s.size() && (isdigit((unsigned char)s[i]) || s[i] == '.' || s[i] == '-' || s[i] == '+' || s[i] == 'e' || s[i] == 'E')) i++;
        return stod(s.substr(st, i - st));
    }
    J val() {
        ws(); char c = s[i];
        if (c == '"') { J j; j.t = J::STR; j.s = str(); return j; }
        if (c == '[') {
            J j; j.t = J::ARR; i++;
            ws(); if (s[i] == ']') { i++; return j; }
            for (;;) { j.a.push_back(val()); ws(); if (s[i] == ']') { i++; return j; } i++; }
        }
        if (c == '{') {
            J j; j.t = J::OBJ; i++;
            ws(); if (s[i] == '}') { i++; return j; }
            for (;;) { string k = str(); ws(); i++; j.o.emplace_back(k, val()); ws(); if (s[i] == '}') { i++; return j; } i++; }
        }
        if (c == 't') { i += 4; J j; j.t = J::B; j.b = true; return j; }
        if (c == 'f') { i += 5; J j; j.t = J::B; j.b = false; return j; }
        if (c == 'n') { i += 4; J j; return j; }
        J j; j.t = J::NUM; j.n = num(); return j;
    }
    J root() { J j = val(); ws(); return j; }
};
string esc(const string& s) {
    string r;
    for (char c : s) {
        switch (c) {
            case '"': r += "\\\""; break;
            case '\\': r += "\\\\"; break;
            case '\n': r += "\\n"; break;
            case '\t': r += "\\t"; break;
            case '\r': r += "\\r"; break;
            default: r += c;
        }
    }
    return r;
}
string q(const string& s) { return "\"" + esc(s) + "\""; }
// integral doubles must emit as ints (Jackson 1 != 1.0)
string num(double d) {
    if (d == rint(d) && isfinite(d) && fabs(d) < 9.007199254740992e15)
        return to_string((long long)d);
    ostringstream oss;
    oss << setprecision(17) << d;
    return oss.str();
}

int main() {
    string in((istreambuf_iterator<char>(cin)), istreambuf_iterator<char>());
    J root = P(in).root();

    vector<string> verts;
    if (const J* vj = root.get("vertices")) for (auto& e : vj->a) verts.push_back(e.str());
    vector<tuple<string, string, double>> edges;
    if (const J* ej = root.get("edges")) for (auto& e : ej->a) {
        edges.push_back({ e.get("from")->str(), e.get("to")->str(), e.get("weight")->num() });
    }
    string src = "", tgt = "";
    if (const J* sj = root.get("source")) src = sj->str();
    if (const J* tj = root.get("target")) tgt = tj->str();
    if (src.empty() && !verts.empty()) src = verts[0];
    if (tgt.empty() && !src.empty()) tgt = src;

    map<string, vector<pair<string, double>>> adj;
    for (auto& v : verts) adj[v];
    for (auto& [a, b, w] : edges) {
        adj[a].push_back({ b, w });
        adj[b].push_back({ a, w });
    }

    // Dijkstra, set keyed (dist, vertex) for deterministic tie-breaks
    map<string, double> dist;
    map<string, string> prev;
    set<pair<double, string>> unvisited;
    for (auto& v : verts) { dist[v] = INFINITY; }
    dist[src] = 0;
    unvisited.insert({ 0.0, src });
    while (!unvisited.empty()) {
        auto it = unvisited.begin();
        string u = it->second;
        unvisited.erase(it);
        for (auto& [v, w] : adj[u]) {
            double nd = dist[u] + w;
            if (nd < dist[v]) {
                unvisited.erase({ dist[v], v });
                dist[v] = nd;
                prev[v] = u;
                unvisited.insert({ nd, v });
            }
        }
    }

    // target = provided or farthest reachable (tie -> alphabetical)
    double endDist;
    if (!tgt.empty()) endDist = dist[tgt]; else {
        tgt = src; endDist = dist[src];
        for (auto& v : verts) {
            double d = dist[v];
            if (d != INFINITY && (d > endDist || (d == endDist && v < tgt))) { endDist = d; tgt = v; }
        }
    }

    vector<string> path;
    if (dist[tgt] != INFINITY) {
        for (string c = tgt; !c.empty(); c = prev.count(c) ? prev[c] : "") {
            path.push_back(c);
            if (c == src) break;
        }
        reverse(path.begin(), path.end());
    }

    string dOut = "{", pOut = "[", has = "";
    bool first = true;
    for (auto& v : verts) { if (!first) dOut += ","; first = false; dOut += q(v) + ":" + num(dist[v]); }
    dOut += "}";
    first = true;
    for (auto& v : path) { if (!first) pOut += ","; first = false; pOut += q(v); }
    pOut += "]";
    has = (path.size() ? ",\"target\":" + q(tgt) : "");

    cout << "{\"distances\":" << dOut << ",\"path\":" << pOut << ",\"source\":" << q(src)
         << has << ",\"totalWeight\":" << num(endDist) << "}" << endl;
    return 0;
}