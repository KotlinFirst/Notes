package com.example.notes.data

import com.example.notes.domain.ContentItem
import com.example.notes.domain.Note
import com.example.notes.domain.NotesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class NotesRepositoryImpl @Inject constructor(
    private val notesDao: NotesDao,
    private val imageFileManager: ImageFileManager
) : NotesRepository {

//    private val notesDatabase = NotesDatabase.getInstance(context)
//    private val notesDao = notesDatabase.notesDao()
    override suspend fun addNote(
    title: String,
    content: List<ContentItem>,
    isPinned: Boolean,
    updateAt: Long
) {
        val note =Note(id = 0, title, content.processForStorage(), updateAt, isPinned)
        val noteDbModel = note.toDbModel()
        notesDao.addNote(noteDbModel)
    }

    override suspend fun deleteNote(noteId: Int) {
        val note = notesDao.getNote(noteId).toEntity()
        notesDao.deleteNote(noteId)

        note.content.filterIsInstance<ContentItem.Image>()
            .map { it.url }
            .forEach {
                imageFileManager.deleteImage(it)
            }
    }

    override suspend fun editNote(note: Note) {
        val oldNote = notesDao.getNote(note.id).toEntity() // получаю старую заметку в формате domain
        val oldUrls = oldNote.content.filterIsInstance<ContentItem.Image>().map{it.url} // url картинок старой заметки
        val newUrls = note.content.filterIsInstance<ContentItem.Image>().map{it.url}
        val removeUrls = oldUrls - newUrls
        removeUrls.forEach {
            imageFileManager.deleteImage(it)
        }
        val processContent = note.content.processForStorage() // сохраняю во внутренее хранилище
        val processNote = note.copy(content = processContent)
        notesDao.addNote(processNote.toDbModel())  //добавляю в базу обработанную заметку
    }

    override fun getAllNotes(): Flow<List<Note>> {
        return notesDao.getAllNotes().map {
            it.toEntities()
        }
    }

    override suspend fun getNote(noteId: Int): Note {
        return notesDao.getNote(noteId).toEntity()
    }

    override fun searchNotes(query: String): Flow<List<Note>> {
        return notesDao.searchNotes(query).map {
            it.toEntities()
        }
    }

    override suspend fun switchPinnedStatus(noteId: Int) {
        return notesDao.switchPinnedStatus(noteId)
    }

    private suspend fun List<ContentItem>.processForStorage():List<ContentItem>{
        return map{contentItem ->
            when(contentItem){
                is ContentItem.Image -> {
                    if (imageFileManager.isInternal(contentItem.url)){
                        contentItem
                    }
                    else {
                        val internalPath = imageFileManager.copyImageToInternalStorage(contentItem.url)
                        ContentItem.Image(internalPath)
                    }
                }
                is ContentItem.Text -> contentItem
            }
        }
    }

//    companion object {
//        private val LOCK = Any()
//        private var instance: NotesRepositoryImpl? = null
//
//        fun getInstance(context: Context): NotesRepositoryImpl {
//
//            instance?.let { return it }
//
//            synchronized(LOCK) {
//                instance?.let { return it }
//                return NotesRepositoryImpl(context).also{
//                    instance = it
//                }
//            }
//        }
//    }
}