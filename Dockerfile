FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package \
    && mkdir -p /workspace/exploded \
    && cd /workspace/exploded \
    && jar -xf /workspace/target/TorrentWebsite.war

FROM tomcat:11-jre21-temurin
RUN mkdir -p /usr/local/tomcat/conf/Catalina/localhost \
    && chown -R 1000:1000 /usr/local/tomcat/conf/Catalina
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /workspace/exploded/ /usr/local/tomcat/webapps/ROOT/
ENV DB_PATH=/data/torrent.db
EXPOSE 8080
