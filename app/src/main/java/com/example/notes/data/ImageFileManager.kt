package com.example.notes.data

import android.content.Context
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

class ImageFileManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val imagesDir: File = context.filesDir //в эту папку пишу все internal storage app

    suspend fun copyImageToInternalStorage(url: String): String {
        val fileName = "IMG_${UUID.randomUUID()}.jpg"
        val file = File(imagesDir, fileName) //создание файла в папке imagesDir
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(url.toUri())?.use { inputStream ->
                file.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)

                }
            }
        }
        return file.absolutePath // отправляю полный путь файла внутреннего хранилища
    }

    suspend fun deleteImage(url: String){
        withContext(Dispatchers.IO){
            val file = File(url)
            if (file.exists()&&isInternal(url)){
                file.delete()
            }
        }
    }

    fun isInternal(url:String):Boolean{
        return url.startsWith(imagesDir.absolutePath)   //если url начинается с названия папки внутр.хранилища, значит это картинка внутр хранилища
    }

}