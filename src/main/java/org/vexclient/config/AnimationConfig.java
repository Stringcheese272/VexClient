package org.vexclient.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.vexclient.config.property.CurveProperty;
import org.vexclient.config.property.IntProperty;
import org.vexclient.config.property.Property;

public class AnimationConfig {
   public static ConfigManager config;
   public static final AnimationConfig logo = new AnimationConfig(true, 700, 0);
   public static final AnimationConfig mainMenu = new AnimationConfig(true, 700, 120);
   public static final AnimationConfig modMenu = new AnimationConfig(true, 700, 20);
   public static final AnimationConfig shiftMenu = new AnimationConfig(true, 700, 100);
   public static final List<AnimationConfig> ALL;
   public final IntProperty duration;
   public final IntProperty stagger;
   public final CurveProperty curve;
   public String name;

   public static void init(ConfigManager parent) {
      config = new ConfigManager(parent, "Animations");
      logo.init("Logo");
      mainMenu.init("Main Menu");
      modMenu.init("Mod Menu");
      shiftMenu.init("Shift Menu");
   }

   public AnimationConfig(boolean enabled, int delay, int stagger) {
      this.duration = Property.integer(delay).range(0, 2000, 50).unit("ms");
      this.stagger = Property.integer(stagger).range(0, 300, 10).unit("ms");
      this.curve = Property.curve(1);
   }

   public Map<String, Property> getProperties() {
      Map<String, Property> properties = new LinkedHashMap();
      properties.put("Duration", this.duration);
      properties.put("Stagger", this.stagger);
      properties.put("Curve", this.curve);
      return properties;
   }

   public void init(String name) {
      this.name = name;
      config.property(name + " Duration", this.duration, "How long the animation takes");
      config.property(name + " Stagger", this.stagger, "Delay between items appearing one after another");
      config.property(name + " Curve", this.curve, "Easing of the animation");
   }

   static {
      ALL = List.of(logo, mainMenu, modMenu, shiftMenu);
   }
}
