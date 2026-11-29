# Build environment for the Android APK (tools/build_apk.sh, CI).
# Building this image downloads the Android SDK/NDK and accepts the Android SDK
# license on behalf of whoever runs the build.
FROM docker.io/library/eclipse-temurin:17-jdk-jammy
RUN apt-get update && apt-get install -y --no-install-recommends git unzip curl ca-certificates build-essential \
    && rm -rf /var/lib/apt/lists/*
ENV ANDROID_HOME=/opt/android-sdk
RUN mkdir -p $ANDROID_HOME/cmdline-tools \
    && curl -sSL https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -o /tmp/clt.zip \
    && unzip -q /tmp/clt.zip -d $ANDROID_HOME/cmdline-tools \
    && mv $ANDROID_HOME/cmdline-tools/cmdline-tools $ANDROID_HOME/cmdline-tools/latest && rm /tmp/clt.zip
RUN yes | $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager --licenses > /dev/null \
    && $ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager \
       "platforms;android-34" "build-tools;34.0.0" "platform-tools" "ndk;27.2.12479018" "cmake;3.22.1" > /dev/null
RUN curl -sSL https://services.gradle.org/distributions/gradle-8.7-bin.zip -o /tmp/g.zip \
    && unzip -q /tmp/g.zip -d /opt && rm /tmp/g.zip
ENV PATH=/opt/gradle-8.7/bin:$PATH
# Rust (the engine's workspace needs >= 1.95) with the Android arm64 target
ENV RUSTUP_HOME=/opt/rustup CARGO_HOME=/opt/cargo PATH=/opt/cargo/bin:/opt/gradle-8.7/bin:$PATH
RUN curl -sSf https://sh.rustup.rs | sh -s -- -y --profile minimal --default-toolchain 1.99.0 \
       --target aarch64-linux-android --no-modify-path \
    && chmod -R a+rwX /opt/cargo /opt/rustup
ENV ANDROID_NDK_HOME=/opt/android-sdk/ndk/27.2.12479018
