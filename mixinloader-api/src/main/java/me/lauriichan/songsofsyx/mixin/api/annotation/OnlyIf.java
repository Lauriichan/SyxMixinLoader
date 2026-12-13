package me.lauriichan.songsofsyx.mixin.api.annotation;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.CLASS;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

@Retention(CLASS)
@Target({
    METHOD,
    TYPE,
    FIELD
})
public @interface OnlyIf {
    
    Mod[] mod() default {};

}
