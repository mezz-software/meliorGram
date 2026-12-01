package com.exteragram.messenger.preferences

import android.content.Context
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import android.os.SystemClock
import android.view.View
import android.view.animation.BounceInterpolator
import android.widget.ImageView
import com.exteragram.messenger.meliorLabShake
import com.exteragram.messenger.meliorLabStrength
import com.exteragram.messenger.meliorShvinDrawable
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.MediaController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.utils.PhotoUtilities
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter
import java.io.File

class MeliorPlaygroundActivity : MeliorPreferencesActivity(), SensorEventListener {
    private enum class Item { SHAKE, STRENGTH, DROP, JUMP, GLITCH, LOBOTOMY, ZERO_G, SCREAM, AVATAR, RESET }
    private var sensorManager: SensorManager? = null
    private var lastShake = 0L
    private lateinit var mascot: ImageView
    private var animatedViews = emptyList<View>()
    private var playing = false
    private var scarePlayer: MediaPlayer? = null
    private val reset = Runnable { resetScene() }

    override fun getTitle() = getString(R.string.MeliorPlayground)

    override fun createView(context: Context): View {
        mascot = image(context)
        sensorManager = context.getSystemService(SensorManager::class.java)
        return super.createView(context)
    }

    override fun onResume() {
        super.onResume()
        mascot.setImageResource(meliorShvinDrawable())
        updateSensor()
    }

    override fun onPause() {
        sensorManager?.unregisterListener(this)
        resetScene()
        stopScareSound()
        super.onPause()
    }

    private fun updateSensor() {
        val manager = sensorManager ?: return
        manager.unregisterListener(this)
        if (meliorLabShake) manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            manager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onSensorChanged(event: SensorEvent) {
        val (x, y, z) = event.values
        val now = SystemClock.uptimeMillis()
        if (x * x + y * y + z * z > 390 && now - lastShake > 1400) {
            lastShake = now
            animateScene(Item.DROP)
        }
    }

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        items.add(UItem.asCustom(mascot, 158))
        items.add(UItem.asHeader(getString(R.string.MeliorLabScene)))
        items.add(uCheck(Item.SHAKE, getString(R.string.MeliorLabShake), meliorLabShake,
            subtext = getString(R.string.MeliorLabShakeInfo)))
        items.add(UItem.asHeader(getString(R.string.MeliorLabStrength)))
        items.add(UItem.asIntSlideView(1, 1, meliorLabStrength.coerceIn(1, 4), 4,
            { "×$it" }, { meliorLabStrength = it }).apply { id = Item.STRENGTH.ordinal + 1 })
        add(items, Item.DROP, R.string.MeliorLabDrop, R.string.MeliorLabDropInfo)
        add(items, Item.JUMP, R.string.MeliorLabJump, R.string.MeliorLabJumpInfo)
        add(items, Item.GLITCH, R.string.MeliorLabGlitch, R.string.MeliorLabGlitchInfo)
        add(items, Item.LOBOTOMY, R.string.MeliorLabLobotomy, R.string.MeliorLabLobotomyInfo)
        add(items, Item.ZERO_G, R.string.MeliorLabZeroG, R.string.MeliorLabZeroGInfo)
        add(items, Item.RESET, R.string.MeliorLabReset, R.string.MeliorLabResetInfo)
        items.add(UItem.asShadow())
        items.add(UItem.asHeader(getString(R.string.MeliorShvin)))
        add(items, Item.SCREAM, R.string.MeliorLabScream, R.string.MeliorLabScreamInfo)
        add(items, Item.AVATAR, R.string.MeliorLabAvatar, R.string.MeliorLabAvatarInfo)
    }

    private fun add(items: ArrayList<UItem>, item: Item, title: Int, info: Int) {
        items.add(uButton(item, getString(title), subtext = getString(info)))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        val action = Item.entries.getOrNull(item.id - 1) ?: return
        when (action) {
            Item.SHAKE -> toggleBooleanSettingAndRefresh(item) { meliorLabShake = it; updateSensor() }
            Item.SCREAM -> confirm(R.string.MeliorLabScream, R.string.MeliorLabScreamInfo) { showScream() }
            Item.AVATAR -> confirm(R.string.MeliorLabAvatar, R.string.MeliorLabAvatarInfo) { uploadAvatar() }
            Item.RESET -> resetScene()
            Item.STRENGTH -> Unit
            else -> animateScene(action)
        }
    }

    private fun animateScene(action: Item) {
        if (playing || !MeliorMotion.enabled(listView) || !listView.isShown) return
        playing = true
        val scale = meliorLabStrength.coerceIn(1, 4)
        val lift = AndroidUtilities.dp((18 * scale).toFloat()).toFloat()
        val targets = if (action == Item.JUMP) listOf(mascot)
            else List(listView.childCount) { listView.getChildAt(it) }
        animatedViews = targets
        targets.forEachIndexed { index, view ->
            val direction = if (index % 2 == 0) 1 else -1
            val animator = view.animate().setDuration(440).setStartDelay(index * 26L)
                .setInterpolator(BounceInterpolator())
            when (action) {
                Item.DROP -> animator.translationY(lift * (1 + index % 3)).rotation((4 * direction * scale).toFloat()).alpha(.55f)
                Item.JUMP -> animator.translationY(-lift).scaleX(1.12f).scaleY(1.12f)
                Item.GLITCH -> animator.translationX(direction * lift / 2).scaleX(1.09f).alpha(.42f)
                Item.LOBOTOMY -> animator.rotation((15 * direction).toFloat()).scaleX(.72f).scaleY(1.12f).translationX(direction * lift)
                Item.ZERO_G -> animator.translationY(-lift * (1 + index % 2)).rotation((9 * direction).toFloat())
                else -> Unit
            }
            animator.start()
        }
        listView.postDelayed(reset, 820L + targets.size * 26L)
    }

    private fun resetScene() {
        listView.removeCallbacks(reset)
        animatedViews.forEach(::resetView)
        animatedViews = emptyList()
        playing = false
    }

    private fun resetView(view: View) {
        view.animate().cancel()
        view.translationX = 0f
        view.translationY = 0f
        view.rotation = 0f
        view.scaleX = 1f
        view.scaleY = 1f
        view.alpha = 1f
    }

    private fun confirm(title: Int, message: Int, action: () -> Unit) {
        val activity = parentActivity ?: return
        showDialog(AlertDialog.Builder(activity).setTitle(getString(title)).setMessage(getString(message))
            .setPositiveButton(getString(R.string.Continue)) { _, _ -> action() }
            .setNegativeButton(getString(R.string.Cancel), null).create())
    }

    private fun showScream() {
        val activity = parentActivity ?: return
        val shvin = image(activity)
        val shown = showDialog(AlertDialog.Builder(activity).setView(shvin, AndroidUtilities.dp(260f))
            .setPositiveButton(getString(R.string.Close), null).create()) { stopScareSound() }
        if (shown == null) return
        stopScareSound()
        try {
            val player = MediaPlayer.create(activity, R.raw.melior_shvin_scare) ?: return
            scarePlayer = player
            player.setOnCompletionListener { if (scarePlayer === it) stopScareSound() }
            player.setOnErrorListener { failedPlayer, _, _ ->
                if (scarePlayer === failedPlayer) stopScareSound()
                true
            }
            player.start()
        } catch (error: RuntimeException) {
            stopScareSound()
            FileLog.e(error)
        }
    }

    private fun stopScareSound() {
        val player = scarePlayer
        scarePlayer = null
        player?.release()
    }

    private fun uploadAvatar() {
        val activity = parentActivity ?: return
        try {
            val destination = File(activity.cacheDir, "melior-shvin-avatar.jpg")
            activity.resources.openRawResource(meliorShvinDrawable()).use { source ->
                destination.outputStream().use { source.copyTo(it) }
            }
            val dimensions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(destination.absolutePath, dimensions)
            val photo = MediaController.PhotoEntry(0, 0, System.currentTimeMillis(), destination.absolutePath, 0,
                false, dimensions.outWidth, dimensions.outHeight, destination.length())
            PhotoUtilities.setImageAsAvatar(photo, this) {
                notificationCenter.postNotificationName(NotificationCenter.mainUserInfoChanged)
                destination.delete()
            }
        } catch (error: Exception) {
            FileLog.e(error)
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, getString(R.string.MeliorLabAvatarError)).show()
        }
    }

    private fun image(context: Context) = ImageView(context).apply {
        setImageResource(meliorShvinDrawable())
        scaleType = ImageView.ScaleType.FIT_CENTER
        contentDescription = getString(R.string.MeliorShvin)
    }
}
