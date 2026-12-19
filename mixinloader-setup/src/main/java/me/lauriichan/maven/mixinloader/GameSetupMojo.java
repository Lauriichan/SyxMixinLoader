/*
 * Copyright 2026 Lauriichan Licensed under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0 Unless required by applicable law
 * or agreed to in writing, software distributed under the License is
 * distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied. See the License for the specific language
 * governing permissions and limitations under the License.
 */
package me.lauriichan.maven.mixinloader;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import org.apache.maven.plugin.AbstractMojo;
import org.apache.maven.plugin.MojoExecutionException;
import org.apache.maven.plugin.MojoFailureException;
import org.apache.maven.plugins.annotations.LifecyclePhase;
import org.apache.maven.plugins.annotations.Mojo;
import org.apache.maven.plugins.annotations.Parameter;
import org.apache.maven.plugins.annotations.ResolutionScope;
import org.apache.maven.project.MavenProject;

import me.lauriichan.maven.mixinloader.config.CustomOptions.CustomOption;
import me.lauriichan.maven.mixinloader.config.GameSetupConfig;

@Mojo(name = "game-setup", defaultPhase = LifecyclePhase.GENERATE_RESOURCES, threadSafe = true, requiresDependencyResolution = ResolutionScope.COMPILE)
public class GameSetupMojo extends AbstractMojo {

    @Parameter(defaultValue = "${project}", required = true, readonly = true)
    private MavenProject project;

    @Parameter(defaultValue = "${project.build.directory}/songsofsyx", required = true)
    private File gameOutputDir;

    @Parameter(property = "syxmixinloader.gamesetup.skip")
    private boolean skip = false;

    @Parameter(alias = "mod")
    private GameSetupConfig config;

    private void ensureCreated() {
        if (config != null) {
            return;
        }
        config = new GameSetupConfig();
        config.name = project.getName();
        config.description = project.getDescription();
        config.version = project.getVersion();
    }

    @Override
    public void execute() throws MojoExecutionException, MojoFailureException {
        if (skip) {
            return;
        }
        ensureCreated();
        doGameSetup(project, config, gameOutputDir);
    }

    static void doGameSetup(MavenProject project, GameSetupConfig config, File outputDir) throws MojoExecutionException {
        String author = config.author;
        if (author == null || author.isBlank()) {
            author = ProjectHelper.authorFromProject(project);
        }

        StringBuilder builder = new StringBuilder();
        builder.append("NAME=\"").append(config.name).append("\",\n");
        if (config.description != null) {
            builder.append("DESC=\"").append(config.description).append("\",\n");
        }
        if (author != null) {
            builder.append("AUTHOR=\"").append(author).append("\",\n");
        }
        builder.append("VERSION=\"").append(config.version).append("\",\n");
        if (config.info != null) {
            builder.append("INFO=\"").append(config.info).append("\",\n");
        }
        builder.append("TEXTURE_CACHE_SIZE=").append(config.textureCacheSize.size());

        if (config.options != null) {
            ArrayList<CustomOption> options = new ArrayList<>();
            config.options.append(options);
            StringBuilder indent = new StringBuilder();
            boolean doComma = false;
            for (CustomOption option : options) {
                if (doComma) {
                    builder.append(',');
                }
                builder.append('\n').append(indent);
                if (option.key != null) {
                    builder.append(option.key).append('=');
                }
                doComma = !option.writeToBuilder(indent, builder);
            }
        }
        builder.append("\n");

        if (!outputDir.exists()) {
            outputDir.mkdirs();
        }
        File file = new File(outputDir, "_Info.txt");
        try (FileWriter writer = new FileWriter(file, StandardCharsets.UTF_8, false)) {
            writer.write(builder.toString());
        } catch (IOException e) {
            throw new MojoExecutionException("Failed to create _Info.txt", e);
        }
    }

}
