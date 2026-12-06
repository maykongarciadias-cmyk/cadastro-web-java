FROM eclipse-temurin:21-jdk-alpine

WORKDIR /app

COPY lib/ ./lib/
COPY public/ ./public/
COPY src/ ./src/

RUN mkdir -p bin && javac -encoding UTF-8 -d bin src/*.java

EXPOSE 8080

CMD ["java", "-cp", "bin:lib/*", "ServidorCadastro"]