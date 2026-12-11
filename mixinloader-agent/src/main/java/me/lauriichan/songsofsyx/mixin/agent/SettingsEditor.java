package me.lauriichan.songsofsyx.mixin.agent;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map.Entry;
import java.util.Optional;

final class SettingsEditor {

    private static class Reader {

        private final String string;
        private final int length;
        private int position;

        public Reader(Path path) throws IOException {
            this.string = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            this.length = string.length();
        }

        public boolean hasNext() {
            boolean isComment = false;
            while (position + 1 < length) {
                if (string.charAt(position) == '*' && position + 1 < length && string.charAt(position + 1) == '*') {
                    isComment = true;
                    position++;
                    continue;
                }
                char ch = string.charAt(position);
                if (isNewLine(ch)) {
                    isComment = false;
                    continue;
                }
                if (isComment || ch == ' ' || ch == '\t') {
                    position++;
                    continue;
                }
                return true;
            }
            return false;
        }

        private boolean isNewLine(char ch) {
            if (ch == '\r' || ch == '\n') {
                position++;
                if (position + 1 < length && string.charAt(position) == '\n') {
                    position++;
                }
                return true;
            }
            return false;
        }

        public String nextKey() {
            int i = position;
            for (; string.charAt(i) != ':'; i++) {
                if (i + 1 >= length) {
                    // Don't really care why
                    throw new IllegalStateException("Failed to parse settings key: " + string.substring(0, i));
                }
            }
            try {
                return string.substring(position, i).trim();
            } finally {
                position = i + 1;
                hasNext();
            }
        }

        private String readQuoted() {
            int start = position + 1;
            while (++position < length) {
                char ch = string.charAt(position);
                if (ch == '"' && position + 1 < length && string.charAt(position + 1) == ',') {
                    try {
                        return string.substring(start, position);
                    } finally {
                        position += 2;
                    }
                }
            }
            throw new IllegalStateException("Failed to parse settings quoted value");
        }

        public Object nextValue() {
            char ch = string.charAt(position);
            switch (ch) {
            case '"' -> {
                return readQuoted();
            }
            case '[' -> {
                ArrayList<String> list = new ArrayList<>();
                position++;
                while (hasNext()) {
                    ch = string.charAt(position);
                    if (ch == '"') {
                        list.add(readQuoted());
                    } else if (ch == ']') {
                        if (++position < length && string.charAt(position) == ',') {
                            position++;
                        }
                        return list;
                    } else {
                        throw new IllegalStateException("Failed to parse settings value array");
                    }
                }
                throw new IllegalStateException("Failed to parse settings value array");
            }
            case '{' -> {
                // Here I actually care
                throw new IllegalStateException("Failed to parse settings value (unsupported object type)");
            }
            default -> {
                int start = position;
                while (++position < length) {
                    ch = string.charAt(position);
                    if (isNewLine(ch)) {
                        // Don't really care why
                        throw new IllegalStateException("Failed to parse settings value");
                    }
                    if (ch == ',') {
                        // This is some number value (we just expect integer cause the game doesn't use anything else here)
                        return Integer.parseInt(string.substring(start, position++).trim());
                    }
                }
                // Don't really care why
                throw new IllegalStateException("Failed to parse settings value");
            }
            }
        }

    }

    private final Path file;
    private final HashMap<String, Object> settings = new HashMap<>();

    public SettingsEditor(Path file) {
        this.file = file;
    }

    public Optional<String> getString(String key) {
        if (settings.get(key) instanceof String string) {
            return Optional.of(string);
        }
        return Optional.empty();
    }

    public Optional<Number> getNumber(String key) {
        if (settings.get(key) instanceof Number number) {
            return Optional.of(number);
        }
        return Optional.empty();
    }

    @SuppressWarnings("unchecked")
    public Optional<List<String>> getList(String key) {
        if (settings.get(key) instanceof List<?> list) {
            return Optional.of((List<String>) list);
        }
        return Optional.empty();
    }

    public boolean setString(String key, String value) {
        Object obj = settings.get(key);
        if (obj == null || !(obj instanceof String)) {
            return false;
        }
        settings.put(key, value);
        return true;
    }

    public boolean setNumber(String key, Number value) {
        Object obj = settings.get(key);
        if (obj == null || !(obj instanceof Number)) {
            return false;
        }
        settings.put(key, value);
        return true;
    }

    public boolean setList(String key, List<String> list) {
        Object obj = settings.get(key);
        if (obj == null || !(obj instanceof List<?>)) {
            return false;
        }
        settings.put(key, list);
        return true;
    }

    public void read() throws FileNotFoundException, IOException {
        Reader reader = new Reader(file);
        settings.clear();
        while (reader.hasNext()) {
            String key = reader.nextKey();
            if (settings.containsKey(key)) {
                throw new IllegalStateException("Duplicated key: " + key);
            }
            settings.put(key, reader.nextValue());
        }
    }

    public void write() throws IOException {
        StringBuilder builder = new StringBuilder();
        for (Entry<String, Object> entry : settings.entrySet()) {
            builder.append(entry.getKey()).append(": ");
            if (entry.getValue() instanceof String string) {
                builder.append('"').append(string).append("\",").append(System.lineSeparator());
            } else if (entry.getValue() instanceof List<?> list) {
                Iterator<?> iter = list.iterator();
                builder.append(" [").append(System.lineSeparator());
                while (iter.hasNext()) {
                    String string = iter.next().toString();
                    builder.append("\t\"").append(string).append("\",").append(System.lineSeparator());
                }
                builder.append("],").append(System.lineSeparator());
            } else if (entry.getValue() instanceof Number number) {
                builder.append(number.intValue()).append(',').append(System.lineSeparator());
            } else {
                throw new IllegalArgumentException("Unsupported object type: " + entry.getValue().getClass().getName());
            }
        }
        Files.write(file, builder.toString().getBytes(StandardCharsets.UTF_8), StandardOpenOption.TRUNCATE_EXISTING);
    }

}
