package br.luan.leitura

import android.content.Context
import androidx.core.content.edit
import br.luan.familia.AppMode
import br.luan.familia.ThemeMode
import br.luan.leitura.regras.Tecnica

/** O que muda em cada modo, em uma frase. */
val AppMode.resumo: String
    get() =
        when (this) {
            AppMode.ULTRA -> "Os minutos de hoje e um botão para ler"
            AppMode.MINIMAL -> "Seus textos, busca e leitura do dia"
            AppMode.FULL -> "Tudo: filtros e progresso no topo"
        }

/** Preferências do app. */
class Ajustes(private val contexto: Context) {
    private val p = contexto.applicationContext.getSharedPreferences("ajustes", Context.MODE_PRIVATE)

    /** Gravado na primeira leitura, para uma atualização futura não mudar o modo de ninguém. */
    var modo: AppMode
        get() = AppMode.parse(p.getString("modo", null)) ?: AppMode.initial(contexto).also { modo = it }
        set(v) = p.edit { putString("modo", v.name) }

    var tema: ThemeMode
        get() = ThemeMode.entries.firstOrNull { it.name == p.getString("tema", null) } ?: ThemeMode.SYSTEM
        set(v) = p.edit { putString("tema", v.name) }

    /** Minutos de leitura por dia. */
    var meta: Int
        get() = p.getInt("meta", 10)
        set(v) = p.edit { putInt("meta", v) }

    /** O ritmo do treino em cada técnica; nulo antes do primeiro treino com ela. */
    fun ritmo(t: Tecnica): Int? = p.getInt("ritmo_${t.name}", 0).takeIf { it > 0 }

    fun ritmo(t: Tecnica, ppm: Int) = p.edit { putInt("ritmo_${t.name}", ppm) }

    companion object {
        val METAS = listOf(5, 10, 15, 20)
    }
}
