# Runs the jar built on the host: ./gradlew :geocoder-app:bootJar
FROM eclipse-temurin:21-jre
COPY geocoder-app/build/libs/ /tmp/libs/
# the newest executable jar (the "-plain" one has no dependencies)
RUN cp "$(ls -t /tmp/libs/*.jar | grep -v -- '-plain\.jar$' | head -1)" /app.jar && rm -r /tmp/libs
USER 10001
ENTRYPOINT ["java", "-jar", "/app.jar"]
