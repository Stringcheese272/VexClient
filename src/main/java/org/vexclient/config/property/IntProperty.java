package org.vexclient.config.property;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

public class IntProperty extends Property {
   public int value;
   public final int defaultValue;
   public Integer min;
   public Integer max;
   public int step = 1;
   public String unit = "";

   public IntProperty(int defaultValue) {
      this.value = defaultValue;
      this.defaultValue = defaultValue;
   }

   public IntProperty range(int min, int max) {
      return this.range(min, max, 1);
   }

   public IntProperty range(int min, int max, int step) {
      this.min = min;
      this.max = max;
      this.step = step;
      return this;
   }

   public IntProperty unit(String unit) {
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
      if (element.isInt()) {
         this.value = element.intValue();
      } else if (element.isTextual()) {
         this.value = ColorProperty.parseHexToInt(element.textValue());
      }

   }
}
