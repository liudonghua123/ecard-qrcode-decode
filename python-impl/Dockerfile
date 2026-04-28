# Build stage
FROM python:3.12-slim as builder
WORKDIR /app
RUN pip install uv

COPY pyproject.toml .
RUN uv sync --frozen --no-install-project

# Development stage
FROM python:3.12-slim
WORKDIR /app

# Install dependencies
COPY --from=builder /app/.venv /app/.venv
ENV PATH="/app/.venv/bin:$PATH"

# Copy application
COPY src/ ./src/

# Environment variables
ENV SERVER_PORT=8080
ENV SERVER_HOST=0.0.0.0

EXPOSE 8080

CMD ["python", "-m", "src"]