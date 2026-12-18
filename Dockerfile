FROM eclipse-temurin:17-jdk

WORKDIR /app
COPY UPCValidatorServer.java .
RUN javac UPCValidatorServer.java

EXPOSE 8080
CMD ["java", "UPCValidatorServer"]
