package me.lauriichan.songsofsyx.mixin.api.annotation;

import static java.lang.annotation.RetentionPolicy.CLASS;

import java.lang.annotation.Retention;

@Retention(CLASS)
public @interface Mod {
    
    public static enum ModState {
        
        LOADED,
        ABSENT;
        
    }
    
    public static enum SearchMode {
        
        ANY,
        ID,
        LOAD_ID, // The id the game used to load the mod
        NAME;
        
    }
    
    String value();
    
    SearchMode searchMode() default SearchMode.ID;
    
    ModState state() default ModState.LOADED;

}
