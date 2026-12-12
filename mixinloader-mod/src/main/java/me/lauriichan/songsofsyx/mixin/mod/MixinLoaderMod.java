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
import me.lauriichan.songsofsyx.mixin.api.ModManager;
import script.SCRIPT;

public class MixinLoaderMod implements SCRIPT {

    private static final boolean AGENT_INSTALLED;
    
    static {
        boolean installed;
        try {
            ModManager.get();
            installed = true;
        } catch(NoClassDefFoundError _ignore) {
            installed = false;
        }
        AGENT_INSTALLED = installed;
    }
    
    public static boolean isAgentInstalled() {
        return AGENT_INSTALLED;
    }

    private static final String AGENT_PREFIX = "-javaagent:";

    public MixinLoaderMod() {
        Path agentPath = PATHS.local().ROOT.get().resolve("mixinloader/MixinAgent.jar");
        // TODO: Check if agent needs to be updated
        if (isAgentInstalled()) {
            System.out.println("[MixinLoader] Agent found, booting normally");
            return;
        }
        System.out.println("[MixinLoader] Agent did not load, installing agent...");
        String agentJarPath = agentPath.toString();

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
            if (Files.notExists(agentPath.getParent())) {
                Files.createDirectories(agentPath.getParent());
            }
            try (InputStream in = MixinLoaderMod.class.getClassLoader().getResourceAsStream("META-INF/agent/MixinAgent.jar")) {
                Files.copy(in, agentPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException _ignore) {
            return;
        }

        arguments.add(AGENT_PREFIX + agentJarPath);
        settings.jvmArguments.set(arguments.toArray(String[]::new));
        settings.save();

        // To ensure the agent is loading the mods
        GameHelper.restartWithoutClasspath();
    }

    @Override
    public CharSequence name() {
        return "Mixin Loader";
    }

    @Override
    public CharSequence desc() {
        return "Loads mixin patches";
    }

    @Override
    public SCRIPT_INSTANCE createInstance() {
        return ScriptInstanceDummy.DUMMY;
    }

    @Override
    public boolean forceInit() {
        return true;
    }

}
