FROM python:3.12-slim
WORKDIR /app
COPY ops/runbook-assistant/src ./src
COPY docs/runbooks ./runbooks
ENV PYTHONPATH=/app/src RUNBOOKS_DIR=/app/runbooks
USER 1001
EXPOSE 8095
CMD ["python", "-m", "runbook_assistant.cli"]
