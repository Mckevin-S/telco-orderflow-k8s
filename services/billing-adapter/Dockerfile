# syntax=docker/dockerfile:1.7
FROM mcr.microsoft.com/dotnet/sdk:8.0 AS build
WORKDIR /src
COPY Directory.Build.props global.json ./
COPY src/BillingAdapter.Domain/BillingAdapter.Domain.csproj src/BillingAdapter.Domain/
COPY src/BillingAdapter.Api/BillingAdapter.Api.csproj src/BillingAdapter.Api/
RUN dotnet restore src/BillingAdapter.Api/BillingAdapter.Api.csproj
COPY src ./src
RUN dotnet publish src/BillingAdapter.Api/BillingAdapter.Api.csproj -c Release -o /app --no-restore

FROM mcr.microsoft.com/dotnet/aspnet:8.0-alpine
WORKDIR /app
COPY --from=build --chown=1001:0 /app ./
USER 1001
ENV ASPNETCORE_URLS=http://+:5080 DOTNET_RUNNING_IN_CONTAINER=true
EXPOSE 5080
ENTRYPOINT ["dotnet", "BillingAdapter.Api.dll"]
