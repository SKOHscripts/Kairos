# Image de la version web de Kairos (docs/spec/container-image.md) : un serveur web statique et le contenu de
# Kairos-web.zip de la release, déposé dans web/ par la CI (kmp-image.yml) ; jamais une seconde construction de Kairos.
#
#   unzip Kairos-web.zip -d packaging/docker/web && docker build -t kairos packaging/docker
#
# Base : nginx sans root (utilisateur 101, port 8080), branche stable, épinglée par empreinte ; Dependabot propose la
# nouvelle empreinte, et sa fusion republie l'image de la dernière version finale (container-image.md R8).
FROM nginxinc/nginx-unprivileged:1.30-alpine-slim@sha256:5d8bb9437d74a600ec5dbf90c035451c724dc33eac8d3a71078f6f8612c345f6

ARG VERSION=dev

LABEL org.opencontainers.image.title="Kairos" \
      org.opencontainers.image.description="Kairos web version: the right time for every task. Tasks stay in the browser." \
      org.opencontainers.image.source="https://github.com/SKOHscripts/Kairos" \
      org.opencontainers.image.url="https://skohscripts.github.io/Kairos/" \
      org.opencontainers.image.documentation="https://skohscripts.github.io/Kairos/en/install/" \
      org.opencontainers.image.licenses="AGPL-3.0-or-later" \
      org.opencontainers.image.version="${VERSION}"

# Les pages d'exemple de nginx s'en vont : seul Kairos est servi.
USER root
RUN rm -rf /usr/share/nginx/html/*
USER 101

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY web/ /usr/share/nginx/html/

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
    CMD wget -q --spider http://127.0.0.1:8080/ || exit 1
