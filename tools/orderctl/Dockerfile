FROM golang:1.23-alpine AS build
WORKDIR /src
COPY go.mod ./
COPY . .
RUN CGO_ENABLED=0 go build -trimpath -ldflags="-s -w" -o /orderctl ./cmd/orderctl

# Image distroless : utilisée par l'AnalysisTemplate Argo Rollouts et par les équipes d'exploitation.
FROM gcr.io/distroless/static-debian12:nonroot
COPY --from=build /orderctl /orderctl
ENTRYPOINT ["/orderctl"]
