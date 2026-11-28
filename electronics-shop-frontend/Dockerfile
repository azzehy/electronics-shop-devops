# syntax=docker/dockerfile:1

# ---------- Stage 1: build the Angular app ----------
FROM node:20-alpine AS build
WORKDIR /app

# Install dependencies first (cached until package*.json changes)
COPY package.json package-lock.json ./
RUN npm ci

# Build the production bundle
COPY . .
RUN npx ng build --configuration production

# ---------- Stage 2: serve the static files with nginx ----------
# "unprivileged" image = nginx runs as a normal user and listens on 8080
FROM nginxinc/nginx-unprivileged:1.31.7-alpine
# Apply Alpine security patches released after the base image was built, then drop back to the nginx user
USER root
RUN apk upgrade --no-cache
USER nginx
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/electronics-shop-frontend/browser /usr/share/nginx/html
EXPOSE 8080
