package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.R

const val OFFICIAL_TIKTOK_HANDLE = "@akstudio.officialx"
const val OFFICIAL_TIKTOK_URL = "https://www.tiktok.com/@akstudio.officialx"
const val OFFICIAL_WEBSITE_URL = "https://sites.google.com/view/ak-studio-oficial/inicio"

/**
 * Opens the official AK STUDIO CREATORS TikTok profile safely.
 * Falls back to copying the handle to the clipboard if no browser/app can handle the link.
 */
fun openOfficialTikTok(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(OFFICIAL_TIKTOK_URL))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("TikTok", OFFICIAL_TIKTOK_HANDLE))
        Toast.makeText(context, R.string.tiktok_handle_copied, Toast.LENGTH_SHORT).show()
    }
}

/**
 * Opens the official AK Studio Creators website safely.
 * Falls back to copying the URL to the clipboard if no browser is available.
 */
fun openOfficialWebsite(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(OFFICIAL_WEBSITE_URL))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("AK Studio Web", OFFICIAL_WEBSITE_URL))
        Toast.makeText(context, R.string.website_url_copied, Toast.LENGTH_SHORT).show()
    }
}
