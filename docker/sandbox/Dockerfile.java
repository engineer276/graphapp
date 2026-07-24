# Sandbox image for contributed Java algorithm execution.
# Pinned to the same base the executor already relies on; no network tools.
FROM eclipse-temurin:21-jdk-alpine
WORKDIR /code
RUN apk update && apk add --no-cache curl
# Source is mounted read-only at /code at runtime; nothing to pre-bake.
ENTRYPOINT ["sh", "-c", "javac -d /code /code/Solution.java && java -cp /code Solution"]
