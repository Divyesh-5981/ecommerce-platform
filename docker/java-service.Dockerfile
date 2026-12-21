# One Dockerfile for every Java service. Build it from the repository root:
#   docker build -f docker/java-service.Dockerfile --build-arg SERVICE=catalog-service .

FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
ARG SERVICE
WORKDIR /workspace
RUN apt-get update && apt-get install -y --no-install-recommends unzip && rm -rf /var/lib/apt/lists/*
COPY . .
# The pipeline already ran the tests and checks on this code, so the image build only packages it.
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp -q package -pl services/${SERVICE} -am -DskipTests -Dspotless.check.skip -Dpmd.skip \
    && cp services/${SERVICE}/target/${SERVICE}-*.jar application.jar \
    && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

FROM eclipse-temurin:25.0.5.1_2-jre-noble
# Ubuntu often fixes a package before the base image is built again. The image scan fails on any
# fix we do not have, so we take Ubuntu's updates here.
RUN apt-get update && apt-get upgrade -y --no-install-recommends && rm -rf /var/lib/apt/lists/*
RUN useradd --system --uid 10001 --no-create-home app
WORKDIR /application
COPY --from=build /workspace/extracted/dependencies/ ./
COPY --from=build /workspace/extracted/spring-boot-loader/ ./
COPY --from=build /workspace/extracted/snapshot-dependencies/ ./
COPY --from=build /workspace/extracted/application/ ./
USER 10001
# Half of the container for objects. Code, classes and threads need about 250 MB on top. If both
# together need more than the container has, Linux kills the program without a line in the log.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=50", "-XX:+ExitOnOutOfMemoryError", "-jar", "application.jar"]
