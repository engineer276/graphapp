import requests, json, sys

# Login
resp = requests.post('http://localhost:8080/api/auth/login',
    json={'username':'msttest@test.com','password':'test123'},
    headers={'Content-Type':'application/json'}, timeout=10)
print('Login Status:', resp.status_code)
if resp.status_code != 200:
    print('Login failed:', resp.text[:300])
    # Try with admin
    resp2 = requests.post('http://localhost:8080/api/auth/login',
        json={'username':'admin@graphapp.com','password':'Admin@123'},
        headers={'Content-Type':'application/json'}, timeout=10)
    print('Admin Login Status:', resp2.status_code)
    if resp2.status_code == 200:
        token = resp2.json().get('token','')
        print('Admin login OK')
    else:
        print('Admin login failed:', resp2.text[:300])
        sys.exit(1)
else:
    token = resp.json().get('token','')
    print('User login OK, token:', token[:50]+'...')

headers = {'Authorization': f'Bearer {token}'}

# Test available algorithms
r = requests.get('http://localhost:8080/api/user/algorithms/available', headers=headers, timeout=10)
print('\nGET /api/user/algorithms/available')
print('Status:', r.status_code)
if r.status_code == 200:
    data = r.json()
    print('Algorithms count:', len(data))
    for a in data:
        print(f'  {a["slug"]:25s} category={a["category"]}')
else:
    print('Error:', r.text[:500])

# Test graph 39
r3 = requests.get('http://localhost:8080/api/user/graphs/39', headers=headers, timeout=10)
print('\nGET /api/user/graphs/39')
print('Status:', r3.status_code)
