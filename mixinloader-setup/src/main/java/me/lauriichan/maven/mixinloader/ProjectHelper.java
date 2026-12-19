/*
 * Copyright 2026 Lauriichan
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
 */
package me.lauriichan.maven.mixinloader;

import java.util.List;

import org.apache.maven.model.Developer;
import org.apache.maven.project.MavenProject;

public final class ProjectHelper {

    private ProjectHelper() {
        throw new UnsupportedOperationException();
    }

    public static String authorFromProject(MavenProject project) {
        List<Developer> developers = project.getDevelopers();
        if (developers == null) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < developers.size(); i++) {
            int charCount = 0;
            if (!builder.isEmpty()) {
                if (i + 1 == developers.size()) {
                    builder.append(" and ");
                    charCount = 5;
                } else {
                    builder.append(", ");
                    charCount = 2;
                }
            }
            Developer devel = developers.get(i);
            String name = devel.getName();
            if (name == null) {
                name = devel.getId();
            }
            if (name == null) {
                builder.delete(builder.length() - charCount, builder.length());
                continue;
            }
            builder.append(developers.get(i).getName());
        }
        if (builder.length() != 0) {
            return builder.toString();
        }
        return null;
    }

}
