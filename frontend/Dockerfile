# Image de l'application Angular d'Illico.
# Construite en deux étapes : la première compile l'application, la seconde la sert avec nginx,
# qui transmet aussi les appels /api à l'API : navigateur, application et API restent sur la même origine,
# condition de la session côté serveur et de la protection CSRF (ADR-0003).

# --- Étape 1 : compilation ---------------------------------------------------
FROM node:24-alpine AS compilation
WORKDIR /build

# Les dépendances d'abord : cette couche reste en cache tant que package-lock.json ne change pas
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build -- --configuration production

# --- Étape 2 : service des fichiers ------------------------------------------
# Image nginx qui ne tourne pas en root et écoute sur le port 8080
FROM nginxinc/nginx-unprivileged:alpine
COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=compilation /build/dist/frontend/browser /usr/share/nginx/html

EXPOSE 8080
