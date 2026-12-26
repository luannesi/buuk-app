package br.luan.leitura.regras

/** Conta só o tempo em que a leitura está andando. [relogio] dá os milissegundos do aparelho, que não voltam atrás. */
class Cronometro(private val relogio: () -> Long) {
    private var acumulado = 0L
    private var desde: Long? = null

    val andando: Boolean get() = desde != null
    val ms: Long get() = acumulado + (desde?.let { relogio() - it } ?: 0)

    fun iniciar() {
        if (desde == null) desde = relogio()
    }

    fun pausar() {
        acumulado = ms
        desde = null
    }
}
