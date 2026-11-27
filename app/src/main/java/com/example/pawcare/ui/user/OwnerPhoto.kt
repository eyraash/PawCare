package com.example.pawcare.ui.user

import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

internal fun AppCompatActivity.ownerPhotoPicker(onSelected: (String) -> Unit) =
    registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                onSelected(uri.toString())
            } catch (_: SecurityException) {
                ownerMessage("PawCare could not keep access to this photo. Choose another image.")
            }
        }
    }

internal fun showOwnerPhoto(view: ImageView, uri: String?): Boolean {
    view.setImageURI(uri?.let(Uri::parse))
    val visible = view.drawable != null
    view.visibility = if (visible) View.VISIBLE else View.GONE
    return visible
}
