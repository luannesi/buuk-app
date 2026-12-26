package br.luan.leitura

import android.content.Context
import android.content.Intent
import br.luan.familia.QuickWidget

/** Widget "Ler agora": um toque abre o próximo texto. */
class LerWidget : QuickWidget(R.drawable.widget_ler) {
    override fun target(context: Context, widgetId: Int): Intent = Intent(context, Main::class.java).setAction(Main.LER)

    override fun description(context: Context, widgetId: Int): String = context.getString(R.string.ler_agora)
}
