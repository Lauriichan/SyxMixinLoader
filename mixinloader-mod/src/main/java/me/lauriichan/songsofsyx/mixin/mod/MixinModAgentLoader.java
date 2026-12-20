package me.lauriichan.songsofsyx.mixin.mod;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;

import init.paths.PATHS;
import launcher.LSettings;

final class MixinModAgentLoader {

    private static final String AGENT_PREFIX = "-javaagent:";
    
    private static final Path AGENT_JAR_PATH;
    
    static {
        AGENT_JAR_PATH = PATHS.local().ROOT.get().resolve("mixinloader/MixinAgent.jar");
    }
    
    static void updateAgent() {
        System.out.println("[MixinLoader] Update check done, no update needed cause its not yet checked :)");
        
    }

    static void installAgent() {
        String agentJarPath = AGENT_JAR_PATH.toString();

        LSettings settings = new LSettings();
        ArrayList<String> arguments = new ArrayList<>(Arrays.asList(settings.jvmArguments.get()));
        String[] agents = arguments.stream().filter(arg -> arg.startsWith(AGENT_PREFIX)).toArray(String[]::new);
        for (String agent : agents) {
            if (agent.endsWith("MixinAgent.jar")) {
                arguments.remove(agent); // Old agent delete file
                String path = agent.substring(AGENT_PREFIX.length());
                if (!agentJarPath.equals(path)) {
                    try {
                        Files.deleteIfExists(Paths.get(path));
                    } catch (IOException _ignore) {
                        return;
                    }
                }
            }
        }

        try {
            if (Files.notExists(AGENT_JAR_PATH.getParent())) {
                Files.createDirectories(AGENT_JAR_PATH.getParent());
            }
            try (InputStream in = MixinModAgentLoader.class.getClassLoader().getResourceAsStream("META-INF/agent/MixinAgent.jar")) {
                Files.copy(in, AGENT_JAR_PATH, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exp) {
            throw new IllegalStateException("Failed to install agent", exp);
        }

        arguments.add(AGENT_PREFIX + agentJarPath);
        settings.jvmArguments.set(arguments.toArray(String[]::new));
        settings.save();

        // To ensure the agent is loading the mods
        GameHelper.restartWithoutClasspath();
    }

    private MixinModAgentLoader() {
        throw new UnsupportedOperationException();
    }
    
}
