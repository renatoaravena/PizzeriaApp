# @Promocionable se lee con reflection, si R8 la borra no funcionan las promociones
-keep @interface com.pizzeria.data.model.Promocionable
-keep @com.pizzeria.data.model.Promocionable class * { *; }
-keepattributes RuntimeVisibleAnnotations
