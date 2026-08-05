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

    map<string, set<string>> adj;
    for (auto& v : verts) adj[v];
    if (const J* ej = root.get("edges")) for (auto& e : ej->a) {
        string a = e.get("from")->str(), b = e.get("to")->str();
        adj[a].insert(b);
        adj[b].insert(a);
    }

    // Deterministic label propagation: iterate vertices in sorted order,
    // adopt the most frequent neighbor label (ties -> smallest label).
    map<string, string> labels;
    for (auto& v : verts) labels[v] = v;
    for (int iter = 0; iter < 10; iter++) {
        bool changed = false;
        for (auto& v : verts) {
            if (adj[v].empty()) continue;
            map<string, long long> cnt;
            for (auto& n : adj[v]) cnt[labels[n]]++;
            // most frequent; ties -> smallest label (std::map iterates sorted)
            string best;
            long long bestCnt = -1;
            for (auto& [lbl, c] : cnt) {
                if (c > bestCnt) { bestCnt = c; best = lbl; }
            }
            if (labels[v] != best) { labels[v] = best; changed = true; }
        }
        if (!changed) break;
    }

    // communities in label first-appearance order, members in input order
    vector<string> commOrder;
    map<string, vector<string>> comms;
    for (auto& v : verts) {
        if (!comms.count(labels[v])) commOrder.push_back(labels[v]);
        comms[labels[v]].push_back(v);
    }

    string labelsOut = "{", commsOut = "{";
    bool first = true;
    for (auto& v : verts) {
        if (!first) labelsOut += ",";
        first = false;
        labelsOut += q(v) + ":" + q(labels[v]);
    }
    labelsOut += "}";
    first = true;
    for (auto& lbl : commOrder) {
        if (!first) commsOut += ",";
        first = false;
        commsOut += q(lbl) + ":[";
        bool f2 = true;
        for (auto& v : comms[lbl]) { if (!f2) commsOut += ","; f2 = false; commsOut += q(v); }
        commsOut += "]";
    }
    commsOut += "}";

    cout << "{\"labels\":" << labelsOut << ",\"communities\":" << commsOut
         << ",\"numCommunities\":" << commOrder.size() << "}" << endl;
    return 0;
}