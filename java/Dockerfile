FROM eclipse-temurin:25.0.5.1_2-jdk-jammy

RUN if ! command -v curl >/dev/null 2>&1; then \
  apt-get update && apt-get install -y --no-install-recommends curl && \
  rm -rf /var/lib/apt/lists/*; \
  fi

RUN groupadd --system app \
  && useradd --system --gid app --create-home --shell /bin/bash app

WORKDIR /workspace

ENV GRADLE_USER_HOME=/home/app/.gradle \
  SPRING_DEVTOOLS_RESTART_ENABLED=true \
  SPRING_DEVTOOLS_LIVERELOAD_ENABLED=true \
  JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

COPY --chown=app:app gradlew settings.gradle.kts build.gradle.kts ./
COPY --chown=app:app gradle ./gradle

RUN chmod +x ./gradlew \
  && mkdir -p /home/app/.gradle \
  && chown -R app:app /workspace /home/app

USER app

RUN ./gradlew --version --no-daemon

COPY --chown=app:app . .

EXPOSE 8080 35729
