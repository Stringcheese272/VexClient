package org.vexclient.config.property;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

public class FloatProperty extends Property {
   public float value;
   public final float defaultValue;
   public Float min;
   public Float max;
   public float step = 0.1F;
   public String unit = "";

   public FloatProperty(float defaultValue) {
      this.value = defaultValue;
      this.defaultValue = defaultValue;
   }

   public FloatProperty range(float min, float max, float step) {
      this.min = min;
      this.max = max;
      this.step = step;
      return this;
   }

   public FloatProperty unit(String unit) {
      this.unit = unit;
      return this;
   }

   public boolean hasRange() {
      return this.min != null && this.max != null;
   }

   public void reset() {
      this.value = this.defaultValue;
      this.isReset = true;
   }

   public JsonNode toJson() {
      return JsonNodeFactory.instance.numberNode(this.value);
   }

   public void loadFromJson(JsonNode element) {
      if (element.isNumber()) {
         this.value = element.floatValue();
      }

   }
}
