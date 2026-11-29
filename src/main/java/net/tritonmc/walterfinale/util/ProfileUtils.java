package net.tritonmc.walterfinale.util;

import com.google.common.collect.ImmutableMultimap;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.UUID;

public class ProfileUtils {

    private static final String SKIN_FALLBACK = "Steve";

    public static ResolvableProfile UNRESOLVED = ResolvableProfile.createUnresolved(SKIN_FALLBACK);

    public static ResolvableProfile createProfile(UUID profileUUID, String name, String skinValue, String skinSignature)
    {
        if (skinValue.isEmpty())
        {
            return ResolvableProfile.createUnresolved(SKIN_FALLBACK);
        }
        PropertyMap propertyMap = new PropertyMap(ImmutableMultimap.of(
                "textures", new Property("textures", skinValue, skinSignature)
        ));
        return ResolvableProfile.createResolved(new GameProfile(profileUUID, name, propertyMap));
    }

}
