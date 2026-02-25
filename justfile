version := "0.1.0-SNAPSHOT"
jar     := "chamber-cli-" + version + ".jar"

# Build the fat JAR and copy it to release/
build:
    mvn clean package -DskipTests
    mkdir -p release
    cp cli/target/{{jar}} release/chamber.jar
    @echo "Built release/chamber.jar"
    @if [ -d ~/.bin ]; then cp release/chamber.jar ~/.bin/chamber.jar && echo "Copied to ~/.bin/chamber.jar"; fi

# Build without cleaning first
package:
    mvn package -DskipTests
    mkdir -p release
    cp cli/target/{{jar}} release/chamber.jar
    @echo "Built release/chamber.jar"
    @if [ -d ~/.bin ]; then cp release/chamber.jar ~/.bin/chamber.jar && echo "Copied to ~/.bin/chamber.jar"; fi

# Run the CLI from the release jar
run *ARGS:
    java --enable-preview -jar release/chamber.jar {{ARGS}}

# Remove build artifacts
clean:
    mvn clean
    rm -rf release
