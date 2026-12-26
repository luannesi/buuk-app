package br.luan.leitura

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class Buuk : Application() {
    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(this)
    }
}
