package com.wishlist.app

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput

/**
 * The buttons on a notification (owner, 2 January 2027): Accept / Decline for a friend request, Join / Decline for an
 * invitation (Join opens the app: you choose a wishlist there), Reply for a chat message. They work without opening the
 * app; when it didn't work, the same notification comes back and says so.
 */
class PushButtons : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val key = i.getStringExtra(KEY).orEmpty()
        val nid = i.getIntExtra(NID, 0)
        val typed = RemoteInput.getResultsFromIntent(i)?.getCharSequence(TEXT)?.toString()?.trim().orEmpty()
        val yes = i.getBooleanExtra(YES, false)
        val done = goAsync()
        Sync.later {
            try {
                kotlinx.coroutines.withTimeoutOrNull(9_000) { Repo.load(c); act(c, key, yes, typed, nid) }
            } finally {
                ListStore.finishBackground()
                done.finish()
            }
        }
    }

    companion object {
        private const val KEY = "key"
        private const val NID = "nid"
        private const val YES = "yes"
        const val TEXT = "text"

        /** What a button does: "r:" a friend request, "g:", "x:" and "i:" an invitation, "c:" a message to that friend. */
        internal suspend fun act(c: Context, key: String, yes: Boolean, typed: String, nid: Int) {
            val id = key.drop(2)
            val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            try {
                when (key.take(2)) {
                    "r:" -> Friends.answer(c, id, yes)
                    "g:" -> Groups.decline(c, id)
                    "x:" -> Exchanges.decline(c, id)
                    "i:" -> { GiftInvites.decline(c, id); Notifications.forget(c) { it.kind == "gl_invite" && it.listKey == key } }
                    // Offline it waits in the chat, and goes by itself later (ChatOutbox).
                    "c:" -> if (typed.isNotEmpty()) {
                        ChatOutbox.sendOne(c, ChatOutbox.add(c, id, ChatContent(true, text = typed)))
                        if (ChatOutbox.read(c).any { it.peer == id && it.failed }) throw IllegalStateException("not sent")
                    }
                }
                nm.cancel(nid)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                failed(c, nm, key, nid)
            }
        }

        private fun failed(c: Context, nm: NotificationManager, key: String, nid: Int) {
            val open = Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val chat = key.startsWith("c:")
            if (chat) open.putExtra(MainActivity.OPEN_CHAT, key.drop(2)) else open.putExtra(MainActivity.OPEN_NOTES, true)
            val b = NotificationCompat.Builder(c, if (chat) Alerts.MESSAGES_CHANNEL else Alerts.FRIENDS_CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(if (chat) tr("Your message wasn’t sent") else tr("That didn’t work"))
                .setContentText(if (chat) tr("Tap to open the chat and try again.") else tr("Check your connection, then tap to try again in the app."))
                .setContentIntent(PendingIntent.getActivity(c, nid, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                .setSilent(true).setAutoCancel(true)
            nm.notify(nid, b.build())
        }

        private fun press(c: Context, nid: Int, key: String, yes: Boolean, typing: Boolean = false): PendingIntent {
            val i = Intent(c, PushButtons::class.java).setAction("$key $yes").putExtra(KEY, key).putExtra(YES, yes).putExtra(NID, nid)
            // Android adds what you typed to this intent, so only the reply's may be changed.
            val change = if (typing && android.os.Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else if (typing) 0 else PendingIntent.FLAG_IMMUTABLE
            return PendingIntent.getBroadcast(c, nid, i, change or PendingIntent.FLAG_UPDATE_CURRENT)
        }

        fun yesNo(c: Context, b: NotificationCompat.Builder, nid: Int, key: String) {
            b.addAction(0, tr("Accept"), press(c, nid, key, true))
            b.addAction(0, tr("Decline"), press(c, nid, key, false))
        }

        /** [open]: the app with the invitation. */
        fun invite(c: Context, b: NotificationCompat.Builder, nid: Int, open: PendingIntent, key: String) {
            b.addAction(0, tr("Join"), open)
            b.addAction(0, tr("Decline"), press(c, nid, key, false))
        }

        fun reply(c: Context, b: NotificationCompat.Builder, nid: Int, friend: String) {
            val box = RemoteInput.Builder(TEXT).setLabel(tr("Message")).build()
            b.addAction(NotificationCompat.Action.Builder(0, tr("Reply"), press(c, nid, "c:$friend", true, typing = true)).addRemoteInput(box).setAllowGeneratedReplies(true).build())
        }
    }
}
