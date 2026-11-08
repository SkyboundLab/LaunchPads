#!/usr/bin/env bash
# Build LaunchPads without Maven (the sandbox egress relay resets Maven's
# downloads of the Paper API; curl works, so the API jars are fetched once
# into ~/workspace/.deps/paper-1.20.4/ and javac compiles against them).
# The pom.xml in this dir is still the canonical build for a normal machine:
# `mvn package` there downloads the same 1.20.4 Paper API.
set -euo pipefail
cd "$(dirname "$0")"
DEP=~/workspace/.deps/paper-1.20.4
CP="$DEP/paper-api-1.20.4.jar:$DEP/adventure-api-4.16.0.jar:$DEP/adventure-key-4.16.0.jar:$DEP/bungeecord-chat-1.20.jar:/root/.m2/repository/net/kyori/examination-api/1.3.0/examination-api-1.3.0.jar:/root/.m2/repository/com/google/guava/guava/32.1.1-jre/guava-32.1.1-jre.jar:/root/.m2/repository/org/jetbrains/annotations/23.0.0/annotations-23.0.0.jar"
JAVA=~/jdk-25/bin/javac
JAR=~/jdk-25/bin/jar
rm -rf target/classes
mkdir -p target/classes
"$JAVA" --release 17 -cp "$CP" -d target/classes $(find src/main/java -name "*.java")
cp -r src/main/resources/* target/classes/
"$JAR" --create --file "target/LaunchPads-1.0.0.jar" -C target/classes .
sha256sum target/LaunchPads-1.0.0.jar
