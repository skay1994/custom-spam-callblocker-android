package dev.skay1994.callblocker.screening

data class BlockNotification(
    val title: String,
    val text: String,
)

object BlockNotificationPlanner {

    fun plan(
        enabled: Boolean,
        number: String,
        filterLabel: String,
        title: String,
        template: String,
    ): BlockNotification? {
        if (!enabled) return null

        return BlockNotification(
            title = title,
            text = template.format(number, filterLabel),
        )
    }
}
