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
    vector<pair<string, string>> edges;
    if (const J* ej = root.get("edges")) for (auto& e : ej->a) {
        edges.push_back({ e.get("from")->str(), e.get("to")->str() });
    }
    string src;
    if (const J* sj = root.get("source")) src = sj->str();
    if (src.empty() && !verts.empty()) src = verts[0];

    map<string, set<string>> adj;
    for (auto& v : verts) adj[v];
    for (auto& [a, b] : edges) { adj[a].insert(b); adj[b].insert(a); }

    // BFS with alphabetically sorted neighbors for deterministic order
    vector<string> order;
    set<string> visited;
    queue<string> qu;
    qu.push(src); visited.insert(src);
    while (!qu.empty()) {
        string u = qu.front(); qu.pop();
        order.push_back(u);
        for (auto& w : adj[u]) if (!visited.count(w)) { visited.insert(w); qu.push(w); }
    }

    string orderOut = "[", levelsOut = "{";
    bool first = true;
    for (size_t i = 0; i < order.size(); i++) {
        if (!first) { orderOut += ","; levelsOut += ","; }
        first = false;
        orderOut += q(order[i]);
        levelsOut += q(order[i]) + ":" + to_string(i);
    }
    orderOut += "]";
    levelsOut += "}";

    cout << "{\"path\":" << orderOut << ",\"order\":" << orderOut
         << ",\"levels\":" << levelsOut << ",\"source\":" << q(src) << "}" << endl;
    return 0;
}