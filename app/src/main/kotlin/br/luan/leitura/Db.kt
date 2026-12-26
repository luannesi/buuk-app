package br.luan.leitura

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import br.luan.leitura.regras.Medida
import br.luan.leitura.regras.Tecnica
import java.io.File
import java.util.UUID

/** Um texto trazido pela pessoa. O conteúdo fica em um arquivo: um PDF longo não cabe em uma linha do banco. */
data class TextoProprio(
    val id: String = UUID.randomUUID().toString(),
    val titulo: String,
    val criado: Long = System.currentTimeMillis(),
    val palavras: Int,
    /** A palavra em que a leitura parou. */
    val posicao: Int = 0,
)

/** Uma leitura feita. [teste] é o grupo da medição, ou zero na prática. As que não valem contam só o tempo. */
data class Sessao(
    val ts: Long,
    val texto: String,
    val titulo: String,
    val tecnica: Tecnica,
    val palavras: Int,
    val ms: Long,
    val acertos: Int = 0,
    val perguntas: Int = 0,
    val teste: Int = 0,
    val vale: Boolean = true,
) {
    val medida get() = Medida(palavras, ms, acertos, perguntas)
}

class Db internal constructor(contexto: Context) : SQLiteOpenHelper(contexto, "leitura.db", null, 1) {
    private val pasta = File(contexto.filesDir, "textos").apply { mkdirs() }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("create table textos(id text primary key, titulo text, criado integer, palavras integer, posicao integer)")
        db.execSQL(
            "create table sessoes(ts integer, texto text, titulo text, tecnica text, palavras integer, ms integer, " +
                "acertos integer, perguntas integer, teste integer, vale integer)",
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, antiga: Int, nova: Int) = Unit

    private fun arquivo(id: String) = File(pasta, "$id.txt")

    fun guardar(t: TextoProprio, conteudo: String) {
        arquivo(t.id).writeText(conteudo)
        val v = ContentValues()
        v.put("id", t.id)
        v.put("titulo", t.titulo)
        v.put("criado", t.criado)
        v.put("palavras", t.palavras)
        v.put("posicao", t.posicao)
        writableDatabase.insertWithOnConflict("textos", null, v, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun conteudo(id: String): String = arquivo(id).takeIf { it.exists() }?.readText().orEmpty()

    fun mover(id: String, posicao: Int) {
        writableDatabase.execSQL("update textos set posicao=? where id=?", arrayOf<Any>(posicao, id))
    }

    fun excluir(id: String) {
        writableDatabase.delete("textos", "id=?", arrayOf(id))
        arquivo(id).delete()
    }

    fun textos(): List<TextoProprio> =
        readableDatabase.rawQuery("select id, titulo, criado, palavras, posicao from textos order by criado desc", null).lista {
            TextoProprio(it.getString(0), it.getString(1), it.getLong(2), it.getInt(3), it.getInt(4))
        }

    fun registrar(s: Sessao) {
        val v = ContentValues()
        v.put("ts", s.ts)
        v.put("texto", s.texto)
        v.put("titulo", s.titulo)
        v.put("tecnica", s.tecnica.name)
        v.put("palavras", s.palavras)
        v.put("ms", s.ms)
        v.put("acertos", s.acertos)
        v.put("perguntas", s.perguntas)
        v.put("teste", s.teste)
        v.put("vale", if (s.vale) 1 else 0)
        writableDatabase.insertOrThrow("sessoes", null, v)
    }

    /** Todas, da mais antiga para a mais nova. */
    fun sessoes(): List<Sessao> =
        readableDatabase
            .rawQuery("select ts, texto, titulo, tecnica, palavras, ms, acertos, perguntas, teste, vale from sessoes order by ts", null)
            .lista { c ->
                Sessao(
                    c.getLong(0),
                    c.getString(1),
                    c.getString(2),
                    Tecnica.entries.firstOrNull { it.name == c.getString(3) } ?: Tecnica.LIVRE,
                    c.getInt(4),
                    c.getLong(5),
                    c.getInt(6),
                    c.getInt(7),
                    c.getInt(8),
                    c.getInt(9) == 1,
                )
            }

    private fun <T> Cursor.lista(ler: (Cursor) -> T): List<T> = use { c -> buildList { while (c.moveToNext()) add(ler(c)) } }

    companion object {
        @Volatile private var unico: Db? = null

        fun de(c: Context): Db = unico ?: synchronized(this) { unico ?: Db(c.applicationContext).also { unico = it } }
    }
}
