/*
 * Copyright (C) 2019-2026 HERE Europe B.V.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 * License-Filename: LICENSE
 */
package com.here.platform.artifact.gradle;

import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.GradleRunner;
import org.gradle.testkit.runner.TaskOutcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Builds the sample project which resolves its dependencies from the HERE platform. Uses the credentials resolved the
 * same way as by the plugin (e.g. HERE_CREDENTIALS_FILE or ~/.here/credentials.properties).
 */
class ArtifactResolverAcceptanceTest {

    private static final Path SAMPLE_PROJECT = Path.of("src/acceptanceTest/test-project");

    @TempDir
    Path projectDir;

    @Test
    void buildsSampleProjectWithHereDependencies() throws IOException {
        copySampleProject();
        GradleRunner runner = GradleRunner
            .create()
            .withProjectDir(projectDir.toFile())
            .withPluginClasspath()
            .withArguments("build", "--refresh-dependencies", "--stacktrace")
            .forwardOutput();
        String gradleVersion = System.getProperty("acceptanceTest.gradleVersion", "");
        if (!gradleVersion.isEmpty()) {
            runner.withGradleVersion(gradleVersion);
        }

        BuildResult result = runner.build();

        assertEquals(TaskOutcome.SUCCESS, result.task(":compileJava").getOutcome());
        assertTrue(Files.exists(projectDir.resolve("build/libs/test-project.jar")));
    }

    private void copySampleProject() throws IOException {
        try (Stream<Path> files = Files.walk(SAMPLE_PROJECT)) {
            for (Path source : (Iterable<Path>) files::iterator) {
                Path target = projectDir.resolve(SAMPLE_PROJECT.relativize(source).toString());
                if (Files.isDirectory(source)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(source, target);
                }
            }
        }
    }

}
