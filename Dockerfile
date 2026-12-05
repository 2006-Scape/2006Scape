FROM maven:3.9-eclipse-temurin-8 AS build
WORKDIR /src
COPY . .
RUN mvn -B -pl "2006Scape Server" -am clean package
FROM eclipse-temurin:8-jre
WORKDIR /game
COPY --from=build ["/src/2006Scape Server/", "/game/"]
RUN cp ServerConfig.Sample.json ServerConfig.json && mkdir -p data/characters
EXPOSE 43594 43595 43596 44594 44595 8080
CMD ["java","-jar","target/server-1.0-jar-with-dependencies.jar","-c","ServerConfig.json"]
