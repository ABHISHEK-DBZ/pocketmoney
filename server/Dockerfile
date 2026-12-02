FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /app
COPY . .
RUN ./gradlew :server:installDist --no-daemon

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /app/server/build/install/server /app/server
EXPOSE 8080
ENV PORT=8080
ENV POCKETPILOT_ENV=production
ENTRYPOINT ["/app/server/bin/server"]
