# WebToApp build server: Node 22 + JDK 17 + Android SDK (platform 35, build-tools 35.0.0)
FROM node:22-bookworm-slim AS build
WORKDIR /src/server
COPY server/package.json server/package-lock.json ./
RUN npm ci
COPY server/tsconfig.json ./
COPY server/src ./src
RUN npm run build && npm prune --omit=dev

FROM node:22-bookworm-slim
ENV DEBIAN_FRONTEND=noninteractive
RUN apt-get update && apt-get install -y --no-install-recommends \
      openjdk-17-jdk-headless unzip curl ca-certificates fontconfig fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/*

ENV ANDROID_HOME=/opt/android-sdk \
    ANDROID_SDK_ROOT=/opt/android-sdk \
    JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
ARG CMDLINE_TOOLS=commandlinetools-linux-13114758_latest.zip
RUN mkdir -p $ANDROID_HOME/cmdline-tools \
    && curl -fsSL https://dl.google.com/android/repository/$CMDLINE_TOOLS -o /tmp/clt.zip \
    && unzip -q /tmp/clt.zip -d /tmp/clt && mv /tmp/clt/cmdline-tools $ANDROID_HOME/cmdline-tools/latest \
    && rm -rf /tmp/clt /tmp/clt.zip \
    && yes | $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --licenses > /dev/null \
    && $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --install \
         "platform-tools" "platforms;android-35" "build-tools;35.0.0" > /dev/null

WORKDIR /opt/webtoapp
COPY --from=build /src/server/node_modules ./server/node_modules
COPY --from=build /src/server/dist ./server/dist
COPY server/package.json ./server/
COPY server/public ./server/public
COPY template ./template
RUN chmod +x template/gradlew

# data = DB, icons, keystores, outputs; gradle = shared dependency/build cache (reused between builds)
ENV DATA_DIR=/data \
    TEMPLATE_DIR=/opt/webtoapp/template \
    W2A_GRADLE_USER_HOME=/gradle \
    PORT=3000 \
    HOST=0.0.0.0
VOLUME ["/data", "/gradle"]
EXPOSE 3000
WORKDIR /opt/webtoapp/server
CMD ["node", "--disable-warning=ExperimentalWarning", "dist/index.js"]
