# Runs the packaged application. Build the jar first: sh mvnw clean verify
# The digest fixes exactly which base image we build on. Update it on purpose, not by accident:
# docker pull eclipse-temurin:25-jre-noble, then read the new digest with docker image inspect.
FROM eclipse-temurin:25-jre-noble@sha256:22979b66470fe2b26bfe2716793388ddcc131cc6965772f1d0383c8154138fdd

# The scan (lesson 9) found a fixed glibc security problem that the base image does not yet have.
RUN apt-get update \
 && apt-get install -y --no-install-recommends --only-upgrade libc6 libc-bin locales \
 && rm -rf /var/lib/apt/lists/*

# A fixed non-root user: if the application is taken over, the attacker is not root.
RUN useradd --system --uid 10001 --no-create-home --shell /usr/sbin/nologin app
WORKDIR /app
COPY target/spring-kafka-lab-0.1.0-SNAPSHOT.jar /app/app.jar

USER 10001
# The application listens on 127.0.0.1 by default, which inside a container means "only this
# container". Listen on every address of the container; compose decides who can reach it.
ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
