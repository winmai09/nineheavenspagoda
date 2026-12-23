package com.gammastudio.nineheavenspagoda.client.render;

import com.gammastudio.nineheavenspagoda.client.model.NineHeavensPagodaGeoModel;
import com.gammastudio.nineheavenspagoda.item.NineHeavensPagodaItem;
import software.bernie.geckolib.renderer.GeoItemRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class NineHeavensPagodaItemRenderer extends GeoItemRenderer<NineHeavensPagodaItem> {
    public NineHeavensPagodaItemRenderer() {
        super(new NineHeavensPagodaGeoModel());
        // Uses pagoda_atlas_glowmask.png automatically for glowing amber windows & lavender crystal
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
