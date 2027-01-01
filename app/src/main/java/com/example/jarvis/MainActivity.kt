package com.example.jarvis

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var brain: Brain
    private lateinit var voice: Voice
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        brain = Brain(applicationContext)
        voice = Voice(this, ::handle) { status.text = it }

        status = TextView(this).apply {
            text = "Choose a model to begin"
            textSize = 20f
            gravity = Gravity.CENTER
        }
        val talk = Button(this).apply {
            text = "Talk to Jarvis"
            setOnClickListener { talkPressed() }
        }
        val choose = Button(this).apply {
            text = "Choose model"
            setOnClickListener {
                val pick = Intent(Intent.ACTION_OPEN_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("*/*")
                startActivityForResult(pick, 2)
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            addView(status)
            addView(talk)
            addView(choose)
        })

        if (brain.modelFile.exists()) loadBrain()
    }

    private fun talkPressed() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) voice.listen()
        else requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)
    }

    override fun onRequestPermissionsResult(
        code: Int, permissions: Array<out String>, results: IntArray
    ) {
        if (code == 1 && results.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            voice.listen()
        }
    }

    override fun onActivityResult(code: Int, result: Int, data: Intent?) {
        if (code == 2 && result == RESULT_OK) data?.data?.let(::importModel)
    }

    private fun background(task: () -> Unit) {
        worker.execute {
            try {
                task()
            } catch (e: Exception) {
                runOnUiThread { status.text = "Error: ${e.message}" }
            }
        }
    }

    private fun loadBrain() {
        status.text = "Loading brain..."
        background {
            brain.load()
            runOnUiThread { status.text = "Tap and speak" }
        }
    }

    private fun importModel(uri: Uri) {
        status.text = "Copying model..."
        background {
            brain.close()
            contentResolver.openInputStream(uri)!!.use { input ->
                brain.modelFile.outputStream().use { input.copyTo(it) }
            }
            brain.load()
            runOnUiThread { status.text = "Tap and speak" }
        }
    }

    private fun reply(text: String) {
        status.text = text
        voice.speak(text)
    }

    private fun handle(heard: String) {
        runCommand(this, heard)?.let { reply(it); return }
        status.text = "Thinking..."
        background {
            val answer = brain.ask(heard)
            runOnUiThread { reply(answer) }
        }
    }

    override fun onDestroy() {
        voice.shutdown()
        worker.execute { brain.close() }
        worker.shutdown()
        super.onDestroy()
    }
}
