package net.minecraft.client.renderer.block.dispatch;

import java.util.Objects;
import java.util.function.Predicate;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import org.jspecify.annotations.Nullable;

public class VariantSelector {
   public static <O, S extends StateHolder<O, S>> Predicate<StateHolder<O, S>> predicate(final StateDefinition<O, S> stateDefinition, final String properties) {
      Property<?>[] propertyArray = new Property<?>[4];
      Comparable<?>[] valueArray = new Comparable<?>[4];
      int count = 0;
      int length = properties.length();

      for (int start = 0; start <= length; ) {
         int comma = properties.indexOf(',', start);
         int end = comma < 0 ? length : comma;
         int equals = properties.indexOf('=', start);
         if (equals >= 0 && equals < end) {
            String propertyName = properties.substring(start, equals);
            String propertyValue = properties.substring(equals + 1, end);
            Property<?> property = stateDefinition.getProperty(propertyName);
            if (property == null) {
               throw new RuntimeException("Unknown blockstate property: '" + propertyName + "'");
            }
            Comparable<?> value = getValueHelper(property, propertyValue);
            if (value == null) {
               throw new RuntimeException(
                  "Unknown value: '" + propertyValue + "' for blockstate property: '" + propertyName + "' " + property.getPossibleValues()
               );
            }
            if (count == propertyArray.length) {
               propertyArray = java.util.Arrays.copyOf(propertyArray, count * 2);
               valueArray = java.util.Arrays.copyOf(valueArray, count * 2);
            }
            propertyArray[count] = property;
            valueArray[count] = value;
            count++;
         } else {
            String propertyName = properties.substring(start, end);
            if (!propertyName.isEmpty()) {
               throw new RuntimeException("Unknown blockstate property: '" + propertyName + "'");
            }
         }
         if (comma < 0) {
            break;
         }
         start = comma + 1;
      }

      if (count == 0) {
         return input -> true;
      }
      final int propertyCount = count;
      final Property<?>[] matchedProperties = propertyArray;
      final Comparable<?>[] matchedValues = valueArray;
      return input -> {
         for (int i = 0; i < propertyCount; i++) {
            if (!Objects.equals(input.getValue(matchedProperties[i]), matchedValues[i])) {
               return false;
            }
         }

         return true;
      };
   }

   private static <T extends Comparable<T>> @Nullable T getValueHelper(final Property<T> property, final String next) {
      return property.getValue(next).orElse(null);
   }
}
