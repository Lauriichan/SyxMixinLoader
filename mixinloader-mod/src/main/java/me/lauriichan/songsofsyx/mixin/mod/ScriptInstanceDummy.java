package me.lauriichan.songsofsyx.mixin.mod;

import java.io.IOException;

import script.SCRIPT.SCRIPT_INSTANCE;
import snake2d.util.file.FileGetter;
import snake2d.util.file.FilePutter;

public final class ScriptInstanceDummy implements SCRIPT_INSTANCE {

    public static final ScriptInstanceDummy DUMMY = new ScriptInstanceDummy();
    
    private ScriptInstanceDummy() {
        if (DUMMY != null) {
            throw new UnsupportedOperationException("Singleton");
        }
    }
    
    @Override
    public void update(double _unused) {}

    @Override
    public void save(FilePutter _unused) {}

    @Override
    public void load(FileGetter _unused) throws IOException {}

}
