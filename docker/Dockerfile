# Apache Geode 2.0.4 on Java 21 (the official apachegeode/geode image stops at 1.15.1)
FROM eclipse-temurin:21-jre

ARG GEODE_VERSION=2.0.4
ARG GEODE_SHA256=00b56b41a35726eac2ca0273b0a761a613e96552329a5c43afc97915da91366e

RUN apt-get update && apt-get install -y --no-install-recommends curl ca-certificates \
 && curl -fsSL -o /tmp/geode.tgz \
      https://archive.apache.org/dist/geode/${GEODE_VERSION}/apache-geode-${GEODE_VERSION}.tgz \
 && echo "${GEODE_SHA256}  /tmp/geode.tgz" | sha256sum -c - \
 && tar -xzf /tmp/geode.tgz -C /opt \
 && ln -s /opt/apache-geode-${GEODE_VERSION} /opt/geode \
 && rm /tmp/geode.tgz \
 && apt-get purge -y curl && apt-get autoremove -y && rm -rf /var/lib/apt/lists/*

ENV GEODE_HOME=/opt/geode
ENV PATH=$GEODE_HOME/bin:$PATH
WORKDIR /data

# locator, cache server, JMX manager, HTTP (Pulse / REST)
EXPOSE 10334 40404 1099 7070
CMD ["gfsh"]
