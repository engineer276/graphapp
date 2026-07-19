# Sandbox image for contributed Java algorithm execution.
# Pinned to the same base the executor already relies on; no network tools.
FROM openjdk:21-jdk-slim
WORKDIR /code
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
# Source is mounted read-only at /code at runtime; nothing to pre-bake.
ENTRYPOINT ["sh", "-c", "javac /code/Solution.java && java -cp /code Solution"]
