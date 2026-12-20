package me.lauriichan.songsofsyx.mixinloader.compat;

import me.lauriichan.songsofsyx.mixin.api.IModTransformer;
import me.lauriichan.songsofsyx.mixin.api.annotation.AutoRegister;

@AutoRegister
public class CompatModTransformer implements IModTransformer {

    @Override
    public void transform(ITransformableMod mod) {
        // TODO Auto-generated method stub
        
    }

    @Override
    public boolean transforms(String modId) {
        return false;
    }

}
