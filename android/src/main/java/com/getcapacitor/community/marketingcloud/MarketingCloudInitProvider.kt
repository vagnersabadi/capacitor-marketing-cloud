package com.getcapacitor.community.marketingcloud

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.util.Log

/**
 * Initialises the SDK on every process start, so pushes that arrive while the
 * app is closed are handled before any Activity or WebView exists.
 */
class MarketingCloudInitProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        context?.let {
            try {
                MarketingCloudSetup.initialize(it.applicationContext)
            } catch (e: Exception) {
                Log.e("MarketingCloud", "SDK initialization failed", e)
            }
        }
        return true
    }

    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
}
