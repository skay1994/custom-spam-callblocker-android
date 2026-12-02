# Modelos do app (filtros, envelope de backup e registro) entram no JSON via
# kotlinx.serialization; as consumer rules da biblioteca cobrem os serializers gerados.
# Aqui ficam só os nomes de enum, que o serializer lê em runtime, e as anotações.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

-keepclassmembers enum dev.skay1994.callblocker.** {
    *;
}

# Sem -dontobfuscate: nomes de classes/serializers podem ser ofuscados, mas os
# serializers gerados continuam acessíveis pelo lookup do kotlinx.serialization.
