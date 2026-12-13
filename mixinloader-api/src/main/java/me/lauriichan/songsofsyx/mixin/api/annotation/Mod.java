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
        NAME;
        
    }
    
    String value();
    
    SearchMode searchMode() default SearchMode.ANY;
    
    ModState state() default ModState.LOADED;

}
