FROM eclipse-temurin:25-jdk-noble AS build

WORKDIR /workspace

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl unzip \
    && rm -rf /var/lib/apt/lists/*

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

RUN sed -i 's/\r$//' mvnw \
    && sed -i 's/\r$//' .mvn/wrapper/maven-wrapper.properties \
    && chmod +x mvnw

COPY src/main/ src/main/

RUN ./mvnw --batch-mode --no-transfer-progress \
    -Dmaven.test.skip=true package


FROM eclipse-temurin:25-jre-noble AS runtime

WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 library \
    && useradd --uid 10001 --gid library \
        --no-create-home --shell /usr/sbin/nologin library

COPY --from=build \
    /workspace/target/library-lending-system-0.0.1-SNAPSHOT.jar \
    /app/application.jar

ENV SPRING_PROFILES_ACTIVE=prod
ENV JAVA_TOOL_OPTIONS="-Xms64m -Xmx256m -XX:+ExitOnOutOfMemoryError"

EXPOSE 8080

USER 10001:10001

ENTRYPOINT ["java", "-jar", "/app/application.jar"]