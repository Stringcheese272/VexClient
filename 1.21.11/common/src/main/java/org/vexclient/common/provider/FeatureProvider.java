package org.vexclient.common.provider;

import org.vexclient.common.feature.EntityFeature;
import org.vexclient.common.feature.NetworkFeature;
import org.vexclient.common.feature.PlayerFeature;
import org.vexclient.common.feature.RenderFeature;
import org.vexclient.common.feature.WorldFeature;

public interface FeatureProvider {
   PlayerFeature player();

   WorldFeature world();

   EntityFeature entity();

   RenderFeature render();

   NetworkFeature network();
}
