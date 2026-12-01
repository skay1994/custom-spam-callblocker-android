package dev.skay1994.callblocker.domain

private const val BYTE_ORDER_MARK = "\uFEFF"

fun String.stripBom(): String = trim().removePrefix(BYTE_ORDER_MARK).trim()
