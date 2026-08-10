FROM eclipse-temurin:21-jre-alpine

RUN apk add --no-cache wget

LABEL maintainer="Shubham" \
      app="CampusGuide" \
      description="AI-powered campus help desk"

RUN addgroup -S campusguide && adduser -S campusguide -G campusguide

WORKDIR /app

COPY target/*.jar app.jar

RUN chown campusguide:campusguide app.jar

USER campusguide

EXPOSE 8080

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]