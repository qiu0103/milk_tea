# 管理端 + 顾客 H5 静态构建，由 Nginx 统一托管并反代 API
FROM node:20-alpine AS admin-build
WORKDIR /app
COPY admin-web/package.json admin-web/package-lock.json ./
RUN npm ci
COPY admin-web/ ./
ARG VITE_API_BASE=/api
ENV VITE_API_BASE=$VITE_API_BASE
RUN npm run build

FROM node:20-alpine AS customer-build
WORKDIR /app
COPY customer-app/package.json customer-app/package-lock.json ./
RUN npm ci
COPY customer-app/ ./
ARG VITE_API_BASE=/api
ENV VITE_API_BASE=$VITE_API_BASE
RUN npm run build:h5

FROM nginx:1.27-alpine
COPY deploy/nginx/default.conf /etc/nginx/conf.d/default.conf
COPY --from=admin-build /app/dist /usr/share/nginx/html/admin
COPY --from=customer-build /app/dist/build/h5 /usr/share/nginx/html/h5
EXPOSE 80 8088
