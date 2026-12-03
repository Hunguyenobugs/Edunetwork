# Giai doan 1: Build ung dung bang Maven va OpenJDK 21
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app

# Cache dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy ma nguon va dong goi file JAR
COPY src ./src
RUN mvn clean package -DskipTests -B

# Giai doan 2: Runtime image co san Python 3 + copy JDK 21 tu stage build (khong can apt-get)
FROM python:3.12-slim-bookworm
WORKDIR /app

# Copy toan bo JDK 21 (javac + java) tu stage build
COPY --from=build /opt/java/openjdk /opt/java/openjdk
ENV JAVA_HOME=/opt/java/openjdk
ENV PATH="${JAVA_HOME}/bin:${PATH}"

# Tao user phi root (non-root user) vi ly do bao mat
RUN groupadd -r appgroup && useradd -r -g appgroup -d /app -s /sbin/nologin appuser

# Copy file JAR tu giai doan build
COPY --from=build /app/target/*.jar app.jar

# Thiet lap quyen so huu thu muc cho appuser
RUN chown -R appuser:appgroup /app
USER appuser

# Khai bao port chay
ENV PORT=8080
EXPOSE 8080

# Toi uu hoa RAM cho Render Free (gioi han 512Mi tong RAM):
# -Xmx220m + MaxMetaspaceSize=140m + ReservedCodeCacheSize=48m + UseSerialGC + Xss256k
ENTRYPOINT ["java", "-Xms64m", "-Xmx220m", "-XX:MaxMetaspaceSize=140m", "-XX:ReservedCodeCacheSize=48m", "-Xss256k", "-XX:+UseSerialGC", "-XX:+TieredCompilation", "-XX:TieredStopAtLevel=1", "-Djava.security.egd=file:/dev/./urandom", "-Dserver.port=${PORT}", "-jar", "app.jar"]
