FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY src/UPCValidatorServer.java .

RUN javac --add-modules jdk.httpserver UPCValidatorServer.java

EXPOSE 10000

CMD ["java", "--add-modules", "jdk.httpserver", "UPCValidatorServer"]
