package com.swlxzy.clipper.engine.ytdlp

import android.content.Context
import android.os.Build
import com.chaquo.python.PyObject
import com.chaquo.python.Python
import java.io.File

class YtDlpManager(private val context: Context) {

    val dynamicRootDir: File
        get() = File(context.filesDir, "ytdlp_dynamic")

    fun getQuickJsPath(): String? {
        val nativeDir = context.applicationInfo.nativeLibraryDir ?: return null
        val qjsFile = File(nativeDir, "libqjs.so")
        return if (qjsFile.exists() && qjsFile.canExecute()) {
            qjsFile.absolutePath
        } else if (qjsFile.exists()) {
            qjsFile.absolutePath
        } else {
            null
        }
    }

    fun isAbiSupported(): Boolean {
        return Build.SUPPORTED_ABIS.any { it == "arm64-v8a" }
    }

    fun getEngineModule(): PyObject {
        val py = Python.getInstance()
        return py.getModule("clipper_engine")
    }
}
