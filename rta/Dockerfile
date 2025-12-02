# 多阶段构建 - 明确指定 amd64 架构
FROM --platform=linux/amd64 openjdk:8-jdk-slim AS builder

WORKDIR /app

# 配置阿里云镜像源
RUN sed -i 's/deb.debian.org/mirrors.aliyun.com/g' /etc/apt/sources.list && \
    sed -i 's/security.debian.org/mirrors.aliyun.com/g' /etc/apt/sources.list

# 安装Maven
RUN apt-get update && apt-get install -y \
    maven \
    && rm -rf /var/lib/apt/lists/*

# 复制Maven配置文件
COPY pom.xml .
COPY src ./src

# 编译项目
RUN mvn clean package -DskipTests -Dmaven.compiler.failOnError=false && \
    cp target/ads-1.0-SNAPSHOT.jar /app/app.jar

# 运行阶段 - 明确指定 amd64 架构
FROM --platform=linux/amd64 openjdk:8-jre-slim

ENV TZ=Asia/Shanghai \
    LANG=zh_CN.UTF-8 \
    LANGUAGE=zh_CN:zh \
    LC_ALL=zh_CN.UTF-8

RUN useradd -ms /bin/bash appuser

WORKDIR /app

# 从构建阶段复制JAR文件
COPY --from=builder /app/app.jar /app/app.jar

# JVM 与应用可配参数
ENV JAVA_OPTS="-Xmx3g -Xms1g -Xss256k -XX:MetaspaceSize=256m -XX:+PrintGCDetails -XX:+PrintGCDateStamps -XX:+PrintCommandLineFlags -XX:-OmitStackTraceInFastThrow -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/data/java/dump/ -XX:ErrorFile=/data/java/error/ads_error_%p.log" \
    SPRING_PROFILES_ACTIVE=prod \
    SPRING_REDIS_HOST=172.26.62.236 \
    SPRING_REDIS_PORT=6379 \
    RTA_CACHE_HOURS=1 \
    SERVER_PORT=9988

# 数据与日志目录（可挂载）
RUN mkdir -p /data/java/out /data/java/dump /data/java/error \
    && chown -R appuser:appuser /data /app

USER appuser

EXPOSE 9988

ENTRYPOINT ["sh","-c","java $JAVA_OPTS -Djava.net.preferIPv4Stack=true -Dfile.encoding=UTF-8 -Duser.timezone=$TZ -jar /app/app.jar"]
