package org.vexclient.config.property;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

public class BoolProperty extends Property {
   public boolean value;
   public final boolean defaultValue;

   public BoolProperty(boolean defaultValue) {
      this.value = defaultValue;
      this.defaultValue = defaultValue;
   }

   public void reset() {
      this.value = this.defaultValue;
      this.isReset = true;
   }

   public JsonNode toJson() {
      return JsonNodeFactory.instance.booleanNode(this.value);
   }

   public void loadFromJson(JsonNode element) {
      if (element.isBoolean()) {
         this.value = element.booleanValue();
      }

   }
}
