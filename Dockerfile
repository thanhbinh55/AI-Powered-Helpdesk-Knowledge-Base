FROM node:22-bookworm-slim AS frontend
WORKDIR /build/frontend

COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci

COPY frontend/index.html frontend/vite.config.ts frontend/tsconfig*.json ./
COPY frontend/postcss.config.js frontend/tailwind.config.js ./
COPY frontend/public/ ./public/
COPY frontend/src/ ./src/
RUN VITE_API_BASE_URL='' npm run build

FROM eclipse-temurin:21-jdk-noble AS backend
WORKDIR /build/backend

COPY backend/.mvn/ ./.mvn/
COPY backend/mvnw backend/pom.xml ./
COPY backend/src/ ./src/
# Serve the UI and API from the same origin so session cookies work on reload.
COPY --from=frontend /build/frontend/dist/ ./src/main/resources/static/
RUN ./mvnw --batch-mode --no-transfer-progress -DskipTests package

FROM eclipse-temurin:21-jre-noble
WORKDIR /app

COPY --from=backend /build/backend/target/helpdesk-backend-*.jar ./app.jar
EXPOSE 10000
CMD ["sh", "-c", "exec java -jar app.jar --server.address=0.0.0.0 --server.port=${PORT:-10000}"]
