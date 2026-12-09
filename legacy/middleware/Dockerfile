# Conteneurisation du legacy « tel quel » (étape 1 de la migration) : aucune modification du code.
FROM node:22-alpine
ENV NODE_ENV=production PORT=8090 OMS_DATA_FILE=/data/orders.json
WORKDIR /app
COPY package.json ./
COPY src ./src
RUN mkdir -p /data && chown -R node:node /data
USER node
EXPOSE 8090
HEALTHCHECK --interval=15s --timeout=3s CMD wget -qO- http://127.0.0.1:8090/oms/health || exit 1
CMD ["node", "src/server.js"]
