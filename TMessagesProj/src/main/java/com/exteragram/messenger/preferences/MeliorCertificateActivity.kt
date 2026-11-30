package com.exteragram.messenger.preferences

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.ImageView
import com.exteragram.messenger.badges.MeliorBadges
import com.exteragram.messenger.utils.backgroundScope
import kotlinx.coroutines.launch
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.LocaleController.formatString
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.UItem
import org.telegram.ui.Components.UniversalAdapter

internal class MeliorCertificateActivity : MeliorPreferencesActivity() {
    private enum class Item { DETAILS, IMPORT, EXPORT, REMOVE }

    override fun getTitle(): String = getString(R.string.MeliorCertificates)

    override fun fillItems(items: ArrayList<UItem>, adapter: UniversalAdapter) {
        val certificate = MeliorBadges.installedCertificate(userConfig.clientUserId)
        items.add(UItem.asHeader(getString(R.string.MeliorCertStatus)))
        if (certificate == null) {
            items.add(UItem.asShadow(getString(R.string.MeliorCertMissing)))
        } else {
            items.add(uButton(Item.DETAILS, getString(certificate.role.labelRes), certificate.role.iconRes,
                subtext = getString(R.string.MeliorPermanent)))
            items.add(UItem.asShadow())
        }
        items.add(uButton(Item.IMPORT, getString(R.string.MeliorImportBadge), R.drawable.msg_download))
        if (certificate != null) {
            items.add(uButton(Item.EXPORT, getString(R.string.MeliorExportBadge), R.drawable.msg_share))
            items.add(uButton(Item.REMOVE, getString(R.string.MeliorCertRemove), R.drawable.msg_delete, red = true))
        }
        items.add(UItem.asShadow(getString(R.string.MeliorCertStorageInfo)))
    }

    override fun onClick(item: UItem, view: View, position: Int, x: Float, y: Float) {
        val accountId = userConfig.clientUserId
        val certificate = MeliorBadges.installedCertificate(accountId)
        try {
            when (Item.entries.getOrNull(item.id - 1)) {
                Item.DETAILS -> certificate?.let { showDetails(it, R.string.MeliorCertificates) }
                Item.IMPORT -> startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), IMPORT_BADGE)
                Item.EXPORT -> {
                    MeliorBadges.exportFor(accountId)
                    startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE, "meliorGram.mbadge"), EXPORT_BADGE)
                }
                Item.REMOVE -> if (certificate != null) confirmRemoval(accountId)
                null -> Unit
            }
        } catch (e: MeliorBadges.CertificateError) {
            showError(e.reason)
        } catch (_: ActivityNotFoundException) {
            showError(R.string.MeliorCertPickerError)
        }
    }

    private fun confirmRemoval(accountId: Long) {
        val activity = parentActivity ?: return
        val dialog = AlertDialog.Builder(activity, resourceProvider)
            .setTitle(getString(R.string.MeliorCertRemove))
            .setMessage(getString(R.string.MeliorCertRemoveConfirm))
            .setNegativeButton(getString(R.string.Cancel), null)
            .setPositiveButton(getString(R.string.Delete)) { _, _ ->
                if (userConfig.clientUserId == accountId) {
                    MeliorBadges.removeCertificate(accountId)
                    listView.adapter.update(true)
                }
            }.create()
        showDialog(dialog)
        dialog.redPositive()
    }

    private fun showDetails(certificate: MeliorBadges.Certificate, title: Int) {
        val activity = parentActivity ?: return
        val icon = ImageView(activity).apply {
            setImageResource(certificate.role.iconRes)
            setColorFilter(getThemedColor(Theme.key_profile_verifiedBackground))
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(0, AndroidUtilities.dp(8f), 0, AndroidUtilities.dp(8f))
        }
        showDialog(AlertDialog.Builder(activity, resourceProvider)
            .setTitle(getString(title))
            .setMessage(listOf(getString(certificate.role.labelRes),
                formatString(R.string.MeliorCertAccount, certificate.id.toString()),
                getString(R.string.MeliorPermanent)).joinToString("\n"))
            .setView(icon, 62)
            .setPositiveButton(getString(R.string.OK), null).create())
    }

    private fun showError(reason: Int) {
        val activity = parentActivity ?: return
        showDialog(AlertDialog.Builder(activity, resourceProvider)
            .setTitle(getString(R.string.ErrorOccurred))
            .setMessage(getString(reason))
            .setPositiveButton(getString(R.string.OK), null).create())
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResultFragment(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK || requestCode != IMPORT_BADGE && requestCode != EXPORT_BADGE) return
        val activity = parentActivity ?: return
        val uri = data?.data ?: return
        val resolver = activity.contentResolver
        val accountId = userConfig.clientUserId
        backgroundScope().launch {
            if (requestCode == EXPORT_BADGE) {
                val error = runCatching {
                    val certificate = MeliorBadges.exportFor(accountId)
                    requireNotNull(resolver.openOutputStream(uri, "wt")).use {
                        it.write(certificate.toByteArray(Charsets.UTF_8))
                    }
                }.exceptionOrNull()
                AndroidUtilities.runOnUIThread {
                    if (error != null) showError((error as? MeliorBadges.CertificateError)?.reason ?: R.string.MeliorCertWriteError)
                    else if (parentActivity != null) BulletinFactory.of(this@MeliorCertificateActivity)
                        .createSimpleBulletin(R.raw.info, getString(R.string.MeliorCertExported)).show()
                }
            } else {
                val payload = runCatching {
                    resolver.openInputStream(uri)?.buffered()?.use { input ->
                        val buffer = ByteArray(MeliorBadges.MAX_CERTIFICATE_SIZE + 1)
                        var size = 0
                        while (size < buffer.size) {
                            val read = input.read(buffer, size, buffer.size - size)
                            if (read < 0) break
                            size += read
                        }
                        if (size < buffer.size) String(buffer, 0, size, Charsets.UTF_8) else null
                    }
                }.getOrNull()
                AndroidUtilities.runOnUIThread {
                    if (parentActivity == null || userConfig.clientUserId != accountId) return@runOnUIThread
                    val result = runCatching {
                        payload?.let { MeliorBadges.importCertificate(it, accountId) }
                    }
                    val imported = result.getOrNull()
                    if (imported == null) {
                        showError((result.exceptionOrNull() as? MeliorBadges.CertificateError)?.reason ?: R.string.MeliorBadgeInvalid)
                    } else {
                        listView.adapter.update(true)
                        showDetails(imported, R.string.MeliorBadgeImported)
                    }
                }
            }
        }
    }

    private companion object {
        const val IMPORT_BADGE = 17802
        const val EXPORT_BADGE = 17803
    }
}
