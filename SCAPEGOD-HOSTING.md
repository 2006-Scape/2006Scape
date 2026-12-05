# Scapegod hosting

Java 8 and Docker are supported. Use a TCP-capable VPS for public native clients. Render HTTP web services do not expose the native game TCP ports.

Build: docker build -t scapegod .
Create a persistent host directory: mkdir -p saves
Run: docker run -d --name scapegod --restart unless-stopped -p 43594:43594 -p 43595:43595 -p 43596:43596 -v "$(pwd)/saves:/game/data/characters" scapegod

Back up saves regularly. Review authentication, RSA configuration and legacy password storage before public exposure. Do not expose administrative or unused ports.

Desktop: mvn -B clean package
Run: java -jar "2006Scape Client/target/client-1.0-jar-with-dependencies.jar" -s YOUR_SERVER_HOST

Android: git submodule update --init --recursive, then cd 2006Scape-Android and run ./gradlew assembleDebug with the required Android SDK. The Android submodule is upstream and requires separate branding and host configuration before distribution.

Original graphics and gameplay code remain unchanged. Tutorial Island is enabled in the sample server configuration. Retain GPL notices and verify rights to distributed assets.
