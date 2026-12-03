package dev.skay1994.callblocker.ui

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri

/** Página do projeto: o link é só aberto no navegador, o app nunca faz a requisição. */
val repositoryUrl: String = "https://github.com/skay1994/custom-spam-callblocker-android"

/** Página da última release publicada. */
val latestReleaseUrl: String = "$repositoryUrl/releases/latest"

/** Página da release de [version], sem duplicar o "v" quando ele já vem na versão. */
fun releaseTagUrl(version: String): String = "$repositoryUrl/releases/tag/${releaseTag(version)}"

private fun releaseTag(version: String): String {
    val trimmed = version.trim()
    val withoutPrefix = if (trimmed.startsWith("v", ignoreCase = true)) {
        trimmed.drop(1)
    } else {
        trimmed
    }
    return "v$withoutPrefix"
}

/** Abre [url] no navegador do sistema. */
fun browserIntent(url: String): Intent = Intent(Intent.ACTION_VIEW, url.toUri())

/**
 * Entrega o link ao navegador do sistema; devolve false quando nenhum app responde ao ACTION_VIEW.
 * Não baixa nada nem faz requisição: quem abre a página é o navegador.
 */
fun openBrowser(context: Context, url: String): Boolean =
    runCatching { context.startActivity(browserIntent(url)) }.isSuccess
