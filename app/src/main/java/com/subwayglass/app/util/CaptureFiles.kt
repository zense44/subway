package com.subwayglass.app.util

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** 카메라로 표지판을 찍을 때 쓸 임시 파일 URI (FileProvider, cacheDir/ocr). */
object CaptureFiles {

    fun createImageUri(context: Context): Uri? = runCatching {
        val dir = File(context.cacheDir, "ocr").apply { mkdirs() }
        val file = File(dir, "sign_${System.currentTimeMillis()}.jpg")
        if (!file.exists()) file.createNewFile()
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}
