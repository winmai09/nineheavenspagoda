package com.gammastudio.nineheavenspagoda.client.model;

import com.gammastudio.nineheavenspagoda.NineHeavensPagodaMod;
import com.gammastudio.nineheavenspagoda.item.NineHeavensPagodaItem;
import net.minecraft.util.Identifier;
import software.bernie.geckolib.model.GeoModel;

public class NineHeavensPagodaGeoModel extends GeoModel<NineHeavensPagodaItem> {
    private static final Identifier MODEL = NineHeavensPagodaMod.id("geo/pagoda_lod1.geo.json");
    private static final Identifier TEXTURE = NineHeavensPagodaMod.id("textures/entity/pagoda_atlas.png");
    private static final Identifier ANIMATION = NineHeavensPagodaMod.id("animations/pagoda.animation.json");

    @Override
    public Identifier getModelResource(NineHeavensPagodaItem animatable) {
        return MODEL;
    }

    @Override
    public Identifier getTextureResource(NineHeavensPagodaItem animatable) {
        return TEXTURE;
    }

    @Override
    public Identifier getAnimationResource(NineHeavensPagodaItem animatable) {
        return ANIMATION;
    }
}
