package dev.skay1994.callblocker.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** Página do projeto: o link é só aberto no navegador, o app nunca faz a requisição. */
val repositoryUrl: String = "https://github.com/skay1994/custom-spam-callblocker-android"

/** Página da última release publicada. */
val latestReleaseUrl: String = "$repositoryUrl/releases/latest"

/**
 * Página da release de [version], sem duplicar o "v" quando ele já vem na versão. Uma versão vazia
 * cai na página da última release, em vez de gerar uma URL que não existe.
 */
fun releaseTagUrl(version: String): String {
    val tag = releaseTag(version)
    return if (tag.isEmpty()) latestReleaseUrl else "$repositoryUrl/releases/tag/v$tag"
}

private fun releaseTag(version: String): String {
    val trimmed = version.trim()
    return if (trimmed.startsWith("v", ignoreCase = true)) trimmed.drop(1) else trimmed
}

/** Abre [url] no navegador do sistema. */
fun browserIntent(url: String): Intent = Intent(Intent.ACTION_VIEW, url.toUri())

/**
 * Entrega o link ao navegador do sistema. Devolve false quando nenhum app responde ao ACTION_VIEW
 * ([ActivityNotFoundException]); qualquer outra falha (erro de programação, contexto inválido)
 * propaga em vez de virar "não foi possível abrir o navegador".
 */
fun openBrowser(context: Context, url: String): Boolean = try {
    context.startActivity(browserIntent(url))
    true
} catch (notFound: ActivityNotFoundException) {
    false
}
