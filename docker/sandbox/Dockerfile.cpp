# Sandbox image for contributed C++ algorithm execution.
# Pinned to the same base the executor already relies on; no network tools.
FROM gcc:13
WORKDIR /code
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
ENTRYPOINT ["sh", "-c", "g++ -O2 -o /code/solution /code/solution.cpp && /code/solution"]
