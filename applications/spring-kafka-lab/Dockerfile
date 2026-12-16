# Runs the packaged application. Build the jar first: sh mvnw clean verify
FROM eclipse-temurin:25-jre-noble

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
