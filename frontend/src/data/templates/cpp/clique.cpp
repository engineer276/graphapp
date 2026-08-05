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

vector<string> adjIntersect(const map<string, set<string>>& adj, const set<string>& s, const string& v) {
    vector<string> out;
    const auto& nbrs = adj.at(v);
    for (auto& x : s) if (nbrs.count(x)) out.push_back(x);
    return out;
}

int main() {
    string in((istreambuf_iterator<char>(cin)), istreambuf_iterator<char>());
    J root = P(in).root();

    vector<string> verts;
    if (const J* vj = root.get("vertices")) for (auto& e : vj->a) verts.push_back(e.str());

    map<string, set<string>> adj;
    for (auto& v : verts) adj[v];
    if (const J* ej = root.get("edges")) for (auto& e : ej->a) {
        string a = e.get("from")->str(), b = e.get("to")->str();
        adj[a].insert(b);
        adj[b].insert(a);
    }

    // Bron-Kerbosch with pivot, deterministic order (std::set = sorted iteration)
    vector<vector<string>> cliques;
    function<void(set<string>, set<string>, set<string>)> bk = [&](set<string> r, set<string> p, set<string> x) {
        if (p.empty() && x.empty()) {
            cliques.push_back(vector<string>(r.begin(), r.end()));
            return;
        }
        // pivot = vertex with most neighbors inside p; ties -> smallest label
        string pivot;
        long long best = -1;
        set<string> pu = p;
        pu.insert(x.begin(), x.end());
        for (auto& v : pu) {
            long long c = 0;
            for (auto& n : adj.at(v)) if (p.count(n)) c++;
            if (c > best) { best = c; pivot = v; }
        }
        // candidates: p minus pivot's neighbors (sorted)
        set<string> cand;
        for (auto& v : p) if (!adj.at(pivot).count(v)) cand.insert(v);
        for (auto& v : cand) {
            set<string> r2 = r, p2, x2;
            r2.insert(v);
            for (auto& n : adj.at(v)) {
                if (p.count(n)) p2.insert(n);
                if (x.count(n)) x2.insert(n);
            }
            bk(r2, p2, x2);
            p.erase(v);
            x.insert(v);
        }
    };

    set<string> allVerts(verts.begin(), verts.end());
    bk(set<string>(), allVerts, set<string>());

    // max clique: first longest in cliques list order (deterministic)
    vector<string> maxClique;
    for (auto& c : cliques) if (c.size() > maxClique.size()) maxClique = c;

    string cliquesOut = "[";
    bool first = true;
    for (auto& c : cliques) {
        if (!first) cliquesOut += ",";
        first = false;
        cliquesOut += "[";
        bool f2 = true;
        for (auto& v : c) { if (!f2) cliquesOut += ","; f2 = false; cliquesOut += q(v); }
        cliquesOut += "]";
    }
    cliquesOut += "]";

    string maxOut = "[";
    bool f3 = true;
    for (auto& v : maxClique) { if (!f3) maxOut += ","; f3 = false; maxOut += q(v); }
    maxOut += "]";

    cout << "{\"maxClique\":" << maxOut << ",\"size\":" << maxClique.size()
         << ",\"path\":" << maxOut << ",\"allMaximalCliques\":" << cliquesOut << "}" << endl;
    return 0;
}