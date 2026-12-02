# Modelos do app (filtros, envelope de backup, registro e preferências) entram no JSON/DataStore
# via kotlinx.serialization; as consumer rules da biblioteca cobrem os serializers gerados.
# O keep dos enums protege os nomes lidos em runtime pelo serializer e o AccentColor.name
# persistido no DataStore (ex.: "BLUE"), que não pode ser ofuscado.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-keepattributes SourceFile,LineNumberTable

-keepclassmembers enum dev.skay1994.callblocker.** {
    *;
}

# Sem -dontobfuscate: nomes de classes/serializers podem ser ofuscados, mas os
# serializers gerados continuam acessíveis pelo lookup do kotlinx.serialization.
