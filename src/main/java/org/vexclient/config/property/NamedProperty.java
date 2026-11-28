package org.vexclient.config.property;

public class NamedProperty {
   public String name;
   public Property prop;

   public NamedProperty(String name, Property value) {
      this.name = name;
      this.prop = value;
   }

   public NamedProperty description(String description) {
      this.prop.description = description;
      return this;
   }
}
