package org.vexclient.mod;

import java.util.LinkedHashMap;
import java.util.Map;
import org.vexclient.config.property.ColorProperty;
import org.vexclient.config.property.FloatProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.NamedProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;

public class ModLayout {
   public IntProperty x = Property.integer(0);
   public IntProperty y = Property.integer(0);
   public FloatProperty scale = Property.floatProp(1.0F).range(0.5F, 4.0F, 0.1F).unit("×");
   public ColorProperty bgColor = Property.color(0);
   public ColorProperty fgColor = Property.color(-1);
   public IntProperty radius = Property.integer(0).range(0, 20);
   public SelectProperty font = Property.font(0);
   public boolean renderBackground = true;
   public int width = 0;
   public int height = 0;

   public NamedProperty prop() {
      Map<String, Property> props = new LinkedHashMap();
      put(props, "X", this.x, "Distance from the left of the screen");
      put(props, "Y", this.y, "Distance from the top of the screen");
      put(props, "Scale", this.scale, "Size of the display");
      put(props, "Background Color", this.bgColor, "Fill behind the display");
      put(props, "Foreground Color", this.fgColor, "Color of the text");
      put(props, "Corner Radius", this.radius, "Rounding of the background's corners");
      put(props, "Font", this.font, "Font of the text");
      return Property.namespace(props).named("In-Game Display");
   }

   private static void put(Map<String, Property> props, String name, Property prop, String description) {
      prop.description = description;
      props.put(name, prop);
   }

   public ModLayout() {
   }

   public ModLayout(int width, int height) {
      this.width = width;
      this.height = height;
   }

   public ModLayout(int x, int y, int width, int height) {
      this.x.value = x;
      this.y.value = y;
      this.width = width;
      this.height = height;
   }

   public ModLayout(int x, int y, int width, int height, float scale) {
      this.x.value = x;
      this.y.value = y;
      this.scale.value = scale;
      this.width = width;
      this.height = height;
   }
}
