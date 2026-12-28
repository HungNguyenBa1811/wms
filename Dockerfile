FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY pom.xml mvnw ./
COPY .mvn .mvn
COPY libs libs
COPY services services
COPY discovery-server discovery-server
COPY api-gateway api-gateway
RUN --mount=type=cache,target=/root/.m2 sh ./mvnw -B -q -T 4 package -DskipTests
RUN set -e; for module in discovery-server api-gateway services/*-service; do \
      name=$(basename "$module"); \
      cp "$module"/target/"$name"-*.jar /tmp/application.jar; \
      java -Djarmode=tools -jar /tmp/application.jar extract --layers --destination "/out/$name"; \
    done

FROM eclipse-temurin:17-jre
ARG MODULE
WORKDIR /application
RUN useradd --system wms
COPY --from=build /out/${MODULE}/dependencies/ ./
COPY --from=build /out/${MODULE}/spring-boot-loader/ ./
COPY --from=build /out/${MODULE}/snapshot-dependencies/ ./
COPY --from=build /out/${MODULE}/application/ ./
USER wms
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "application.jar"]
