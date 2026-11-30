package com.exteragram.messenger.badges

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import android.os.SystemClock
import android.util.Base64
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.MessagesController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.SharedConfig
import org.telegram.messenger.UserConfig
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

object MeliorBadges {
    enum class Role(val key: String, val iconRes: Int, val labelRes: Int) {
        DEVELOPER("developer", R.drawable.melior_badge_developer, R.string.MeliorBadgeDeveloper),
        SUPPORTER("supporter", R.drawable.melior_badge_supporter, R.string.MeliorBadgeSupporter),
    }

    const val MAX_CERTIFICATE_SIZE = 2048
    private const val ISSUER = "MIIBojANBgkqhkiG9w0BAQEFAAOCAY8AMIIBigKCAYEAxt1uhMRJeDxKf/vw5Z0ELkxcSdY5+U4v4yVfo1L3QMphHSYupScxD9GGc8sud5/n7whlodHaRZpJsW0u8Xaum+gfvlB9RZ5MiJTrFIe6ESN4NYB5LUH2knv6txtky1OS5lFJHIrVTvGmea4XEcfq9HoQjwMex/hD72USo5Jr5iGaxlJLhN7IBEmvEyMSPkW6z9wXpHbZ3GZPS/YqkCrqZTcYgwD1e1ihGuzkLFKPNaQGfWFEEaG0zTDKII9P0CYt6LWWvOQSwCjPvJLk+S2Ky+wAxVpCX/QhAKBqJW2+5iq9PY9Thp8KPTpeW6siX0CVj2slaScPBHx5GMVDcKQ80rJab4RYN6JBTwYP5qOoBCEjEmLsKaQLb9jx/sITjFv1k2PDuNUpnefy2aAxC55A9qAc9+/Fw/igk6IYyjDjrZo1xW+8W59v9vU0EBjjITPdcKWdtkX/esNdqV3laYsfxZzDtzluShJBibDUQ5QKi4ukn0EvQVR6au5hubSA0lhlAgMBAAE="
    private val issuerKey by lazy {
        KeyFactory.getInstance("RSA").generatePublic(
            X509EncodedKeySpec(Base64.decode(ISSUER, Base64.DEFAULT))
        )
    }
    private val preferences by lazy {
        ApplicationLoader.applicationContext.getSharedPreferences("melior_badge_certificates", Context.MODE_PRIVATE)
    }
    data class Certificate(val id: Long, val role: Role)
    private val certificates by lazy {
        preferences.all.mapNotNull { (key, value) ->
            val certificate = (value as? String)?.let(::verify)
            certificate?.takeIf { it.id.toString() == key }?.let { it.id to it }
        }.toMap().toMutableMap()
    }

    @JvmStatic
    @Synchronized
    fun getRole(id: Long): Role? {
        return installedCertificate(id)?.role
    }

    @Synchronized
    fun installedCertificate(id: Long): Certificate? {
        if (id <= 0) return null
        return certificates[id]
    }

    @JvmStatic
    fun importCertificate(text: String, accountId: Long): Certificate {
        val certificate = parse(text)
        if (certificate.id != accountId) throw CertificateError(R.string.MeliorCertOwner)
        synchronized(this) {
            preferences.edit().putString(certificate.id.toString(), text.trim()).apply()
            certificates[certificate.id] = certificate
        }
        refreshBadges()
        return certificate
    }

    fun removeCertificate(accountId: Long) {
        if (accountId <= 0) return
        synchronized(this) {
            certificates.remove(accountId)
            preferences.edit().remove(accountId.toString()).apply()
        }
        refreshBadges()
    }

    private fun refreshBadges() {
        for (account in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            if (UserConfig.getInstance(account).isClientActivated) {
                NotificationCenter.getInstance(account).postNotificationName(
                    NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_EMOJI_STATUS
                )
            }
        }
    }

    class CertificateError(val reason: Int) : Exception()

    fun exportFor(id: Long): String {
        val text = preferences.getString(id.toString(), null) ?: throw CertificateError(R.string.MeliorCertMissing)
        if (parse(text).id != id) throw CertificateError(R.string.MeliorCertOwner)
        return text
    }

    private fun verify(text: String): Certificate? = runCatching { parse(text) }.getOrNull()

    private fun parse(text: String): Certificate {
        try {
            require(text.length <= MAX_CERTIFICATE_SIZE)
            val parts = text.trim().split('.')
            require(parts.size == 2)
            val payload = Base64.decode(parts[0], Base64.NO_WRAP)
            val signature = Base64.decode(parts[1], Base64.NO_WRAP)
            if (!Signature.getInstance("SHA256withRSA").run {
                initVerify(issuerKey)
                update(payload)
                verify(signature)
            }) throw CertificateError(R.string.MeliorCertSignature)
            val fields = payload.toString(Charsets.UTF_8).split('\n')
            when (fields.first()) {
                "meliorGram-badge-v1" -> require(fields.size == 4 && fields[3].toLong() > 0)
                "meliorGram-badge-v2" -> require(fields.size == 3)
                else -> throw CertificateError(R.string.MeliorBadgeInvalid)
            }
            return Certificate(fields[1].toLong(), Role.entries.first { it.key == fields[2] }).also { require(it.id > 0) }
        } catch (e: CertificateError) { throw e }
        catch (e: Exception) { throw CertificateError(R.string.MeliorBadgeInvalid) }
    }

    @JvmStatic
    fun drawable(userId: Long, color: Int): Drawable? {
        val badge = getRole(userId) ?: return null
        val icon = ContextCompat.getDrawable(ApplicationLoader.applicationContext, badge.iconRes)?.mutate() ?: return null
        return SparklingBadge(icon, color)
    }

    @JvmStatic
    fun before(userId: Long, existing: Drawable?, color: Int, animate: Boolean): Drawable? {
        val mark = drawable(userId, color) ?: return existing
        return BadgePair(mark, existing, animate)
    }

    @JvmStatic
    fun after(userId: Long, existing: Drawable?, color: Int): Drawable? {
        val mark = drawable(userId, color) ?: return existing
        return BadgePair(mark, existing, animate = false, markLast = true)
    }

    @JvmStatic
    fun tintMark(drawable: Drawable?, color: Int) {
        if (drawable is BadgePair) drawable.mark.setTint(color)
    }

    private class SparklingBadge(private val icon: Drawable, private var tint: Int) : Drawable() {
        private val stars = org.telegram.ui.Stars.StarsReactionsSheet.Particles(
            org.telegram.ui.Stars.StarsReactionsSheet.Particles.TYPE_RADIAL, 8)
        init { icon.setTint(tint) }
        override fun draw(canvas: Canvas) {
            icon.bounds = bounds
            if (com.exteragram.messenger.meliorBadgeSparkles && SharedConfig.animationsEnabled()) {
                stars.setBounds(bounds)
                stars.process()
                stars.draw(canvas, tint)
                invalidateSelf()
            }
            icon.draw(canvas)
        }
        override fun setTint(color: Int) { tint = color; icon.setTint(color) }
        override fun getIntrinsicWidth() = icon.intrinsicWidth
        override fun getIntrinsicHeight() = icon.intrinsicHeight
        override fun setAlpha(alpha: Int) { icon.alpha = alpha }
        override fun setColorFilter(filter: ColorFilter?) { icon.colorFilter = filter }
        @Deprecated("Deprecated in Android") override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    private class BadgePair(
        val mark: Drawable,
        private val tail: Drawable?,
        private val animate: Boolean,
        private val markLast: Boolean = false,
    ) : Drawable(), Drawable.Callback {
        private val size = AndroidUtilities.dp(19f)
        private val gap = AndroidUtilities.dp(4f)
        private var startedAt = 0L

        init {
            mark.callback = this
            tail?.callback = this
        }

        override fun getIntrinsicWidth(): Int = size + (tail?.let { gap + it.intrinsicWidth.coerceAtLeast(0) } ?: 0)
        override fun getIntrinsicHeight(): Int = maxOf(size, tail?.intrinsicHeight ?: 0)

        override fun draw(canvas: Canvas) {
            val leadingSize = (bounds.width().toFloat() * size / intrinsicWidth).toInt()
            val spacing = (gap.toFloat() * bounds.width() / intrinsicWidth).toInt()
            val leadingLeft = if (markLast && tail != null) bounds.right - leadingSize else bounds.left
            val leadingTop = bounds.centerY() - leadingSize / 2
            mark.setBounds(leadingLeft, leadingTop, leadingLeft + leadingSize, leadingTop + leadingSize)
            val save = canvas.save()
            if (animate && SharedConfig.animationsEnabled()) {
                val now = SystemClock.uptimeMillis()
                if (startedAt == 0L) startedAt = now
                val progress = ((now - startedAt) / 430f).coerceAtMost(1f)
                val scale = .86f + .14f * progress + .18f * kotlin.math.sin(Math.PI * progress).toFloat()
                canvas.scale(scale, scale, mark.bounds.exactCenterX(), mark.bounds.exactCenterY())
                if (progress < 1f) invalidateSelf()
            }
            mark.draw(canvas)
            canvas.restoreToCount(save)
            if (tail != null) {
                val tailHeight = (bounds.height().toFloat() * tail.intrinsicHeight.coerceAtLeast(0) / intrinsicHeight).toInt()
                val top = bounds.centerY() - tailHeight / 2
                if (markLast) {
                    tail.setBounds(bounds.left, top, leadingLeft - spacing, top + tailHeight)
                } else {
                    tail.setBounds(leadingLeft + leadingSize + spacing, top, bounds.right, top + tailHeight)
                }
                tail.draw(canvas)
            }
        }

        override fun setAlpha(alpha: Int) {
            mark.alpha = alpha
            tail?.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            mark.colorFilter = colorFilter
            tail?.colorFilter = colorFilter
        }

        @Suppress("DEPRECATION")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

        override fun invalidateDrawable(who: Drawable) = invalidateSelf()
        override fun scheduleDrawable(who: Drawable, what: Runnable, at: Long) = scheduleSelf(what, at)
        override fun unscheduleDrawable(who: Drawable, what: Runnable) = unscheduleSelf(what)
    }
}
