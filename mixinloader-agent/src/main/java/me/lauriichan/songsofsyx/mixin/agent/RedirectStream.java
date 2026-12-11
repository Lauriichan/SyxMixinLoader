package me.lauriichan.songsofsyx.mixin.agent;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.OutputStream;

public final class RedirectStream extends OutputStream {

    private final OutputStream[] others;
    
    public RedirectStream(OutputStream... others) throws FileNotFoundException {
        this.others = others;
    }

    @Override
    public void write(int b) throws IOException {
        for (OutputStream other : others) {
            other.write(b);
        }
    }
    
    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        for (OutputStream other : others) {
            other.write(b, off, len);
        }
    }
    
    @Override
    public void flush() throws IOException {
        for (OutputStream other : others) {
            other.flush();
        }
    }
    
    @Override
    public void close() throws IOException {
        for (OutputStream other : others) {
            other.close();
        }
    }

}
