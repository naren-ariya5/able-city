FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Use Google's Maven Central mirror to avoid rate limits on repo.maven.apache.org
RUN mkdir -p /root/.m2 && printf '%s\n' \
  '<settings><mirrors><mirror><id>google-maven-central</id><name>Google Maven Central mirror</name><url>https://maven-central.storage-download.googleapis.com/maven2</url><mirrorOf>central</mirrorOf></mirror></mirrors></settings>' \
  > /root/.m2/settings.xml
COPY pom.xml .
COPY src ./src
RUN for i in 1 2 3; do mvn -B package -DskipTests && break || sleep 20; done; test -f target/*.jar

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java -Xms64m -Xmx256m -XX:+UseSerialGC -XX:MaxMetaspaceSize=128m -Dserver.port=${PORT:-8080} -Dspring.main.lazy-initialization=true -jar app.jar"]
