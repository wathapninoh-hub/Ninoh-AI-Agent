package com.ninoh.aiagent

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import org.json.JSONArray
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private external fun nativeGenerate(modelPath: String, prompt: String, maxTokens: Int): String
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var root: LinearLayout
    private lateinit var transcript: TextView
    private lateinit var input: EditText
    private lateinit var modelStatus: TextView
    private var mode = "Chat"
    private var modelPath = ""
    private var onlineMode = true
    private val apiModel: String get() = prefs.getString("api_model", "gemini-3.1-flash-lite") ?: "gemini-3.1-flash-lite"
    private val prefs by lazy { getSharedPreferences("ninoh", MODE_PRIVATE) }

    companion object {
        private const val PICK_MODEL = 41
        private const val PICK_TEXT = 42
        init { System.loadLibrary("ninoh-native") }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        modelPath = prefs.getString("model_path", "") ?: ""
        onlineMode = prefs.getBoolean("online_mode", true)
        buildScreen()
        append("NINOH AI AGENT", "Tongasoa! Safidio ny Model GGUF raha hampiasa ny AI offline.")
        refreshModel()
    }

    private fun buildScreen() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 18, 16, 12)
            setBackgroundColor(Color.rgb(12, 17, 29))
        }
        val title = TextView(this).apply {
            text = "NINOH AI • HUMANIZER"
            textSize = 22f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 8, 4, 12)
        }
        root.addView(title)
        addNavRow(listOf("Chat", "Coding", "Humanizer"))
        addNavRow(listOf("Online", "Offline"))
        addNavRow(listOf("Detector", "Import TXT", "Rules", "Model", "API"))
        modelStatus = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.rgb(160, 190, 220))
            setPadding(4, 8, 4, 8)
        }
        root.addView(modelStatus)
        val scroll = ScrollView(this)
        transcript = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(8, 8, 8, 18)
            text = ""
        }
        scroll.addView(transcript)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        input = EditText(this).apply {
            hint = "Ampidiro eto ny lahatsoratra..."
            setHintTextColor(Color.LTGRAY)
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(31, 40, 57))
            minLines = 3
            maxLines = 7
            setPadding(12, 10, 12, 10)
        }
        root.addView(input, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "DÉMARRER"
            isAllCaps = false
            setOnClickListener { sendMessage() }
        }, LinearLayout.LayoutParams(-1, -2))
        setContentView(root)
    }

    private fun addNavRow(labels: List<String>) {
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        labels.forEach { label ->
            nav.addView(Button(this).apply {
                text = label
                textSize = 11f
                isAllCaps = false
                setOnClickListener {
                    when (label) {
                        "API" -> editApiSettings()
                        "Online" -> { onlineMode = true; prefs.edit().putBoolean("online_mode", true).apply(); refreshModel(); append("MODE", "Online API no voafidy.") }
                        "Offline" -> { onlineMode = false; prefs.edit().putBoolean("online_mode", false).apply(); refreshModel(); append("MODE", "Offline no voafidy.") }
                        "Rules" -> editRules()
                        "Model" -> pickModel()
                        "Import TXT" -> pickText()
                        "Detector" -> { mode = label; detectText() }
                        else -> {
                            mode = label
                            input.hint = if (mode == "Humanizer") "Apetraho eto ny lahatsoratra tianao hatsaraina..." else "Ampidiro eto ny hafatra..."
                            append("MODE", "Mode $mode no voafidy.")
                        }
                    }
                }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        root.addView(nav)
    }

    private fun append(who: String, message: String) {
        runOnUiThread { transcript.append("\n\n$who\n$message") }
    }

    private fun refreshModel() {
        val state = if (onlineMode) "ONLINE • $apiModel" else "OFFLINE"
        modelStatus.text = "$state | " + if (modelPath.isBlank()) "Model local: tsy misy" else "Model: ${File(modelPath).name}"
    }

    private fun editApiSettings() {
        val keyField = EditText(this).apply {
            hint = "Gemini API Key"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine(true)
            setText(prefs.getString("api_key", "") ?: "")
        }
        val modelField = EditText(this).apply {
            hint = "Model ID"
            setSingleLine(true)
            setText(apiModel)
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 8, 28, 0)
            addView(keyField)
            addView(modelField)
        }
        AlertDialog.Builder(this)
            .setTitle("Gemini API Settings")
            .setMessage("Ampidiro ny API Key-nao. Aza zaraina amin'olona ilay key.")
            .setView(panel)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                prefs.edit()
                    .putString("api_key", keyField.text.toString().trim())
                    .putString("api_model", modelField.text.toString().trim().ifBlank { "gemini-3.1-flash-lite" })
                    .putBoolean("online_mode", true).apply()
                onlineMode = true
                refreshModel()
                Toast.makeText(this, "Voatahiry ny API settings.", Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun pickModel() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, PICK_MODEL)
    }

    private fun pickText() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/*"
        }
        startActivityForResult(intent, PICK_TEXT)
    }

    @Deprecated("Deprecated by Android; retained for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != Activity.RESULT_OK) return
        val uri: Uri = data?.data ?: return
        if (requestCode == PICK_TEXT) {
            worker.execute {
                try {
                    val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    runOnUiThread {
                        input.setText(text.take(30000))
                        Toast.makeText(this, "Voimport-na ny lahatsoratra.", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    append("ERROR", "Tsy voavaky ilay rakitra: ${e.message}")
                }
            }
        } else if (requestCode == PICK_MODEL) {
            worker.execute {
                try {
                    val dest = File(filesDir, "local-model.gguf")
                    contentResolver.openInputStream(uri).use { stream ->
                        requireNotNull(stream) { "Tsy afaka namaky ilay rakitra." }.copyTo(dest.outputStream())
                    }
                    if (dest.length() > 800L * 1024L * 1024L) {
                        dest.delete()
                        runOnUiThread { Toast.makeText(this, "Mihoatra ny 800 MB ilay modely.", Toast.LENGTH_LONG).show() }
                        return@execute
                    }
                    modelPath = dest.absolutePath
                    prefs.edit().putString("model_path", modelPath).apply()
                    runOnUiThread {
                        refreshModel()
                        Toast.makeText(this, "Voaray ny modely: ${dest.length() / (1024 * 1024)} MB", Toast.LENGTH_LONG).show()
                    }
                } catch (e: Exception) {
                    runOnUiThread { Toast.makeText(this, "Tsy tafiditra ilay modely: ${e.message}", Toast.LENGTH_LONG).show() }
                }
            }
        }
    }

    private fun detectText() {
        val text = input.text.toString().trim()
        if (text.length < 80) {
            append("DETECTOR", "Ampidiro aloha ny lahatsoratra (farafahakeliny 80 caractères).")
            return
        }
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val sentences = text.split(Regex("[.!?]+")).filter { it.isNotBlank() }
        val uniqueRatio = words.map { it.lowercase().trim(',', ';', ':') }.toSet().size.toDouble() / words.size.coerceAtLeast(1)
        val avgSentence = words.size.toDouble() / sentences.size.coerceAtLeast(1)
        val repeatedStarts = sentences.map { it.trim().split(Regex("\\s+")).firstOrNull()?.lowercase() ?: "" }
            .groupingBy { it }.eachCount().values.maxOrNull() ?: 0
        val regularity = (avgSentence / 24.0).coerceIn(0.0, 1.0)
        val heuristic = ((1.0 - uniqueRatio) * 45 + regularity * 35 + (repeatedStarts.toDouble() / sentences.size.coerceAtLeast(1)) * 20).toInt().coerceIn(0, 100)
        append("DETECTOR • ESTIMATION", "Indice de régularité textuelle: $heuristic/100.\nTsy porofo izany hoe AI no nanoratra azy. Tsy misy detector afaka manamarina 100% ny niavian'ny lahatsoratra; mety diso ny valiny.")
    }

    private fun editRules() {
        val editor = EditText(this).apply {
            setText(prefs.getString("rules", "Valio amin'ny fomba mazava sy marina."))
            minLines = 4
            setSelection(text.length)
        }
        AlertDialog.Builder(this)
            .setTitle("Custom Rules")
            .setMessage("Ireo toromarika ampidirinao dia ampidirina amin'ny prompt rehetra.")
            .setView(editor)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                prefs.edit().putString("rules", editor.text.toString()).apply()
                Toast.makeText(this, "Voatahiry ny règles.", Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun sendMessage() {
        val message = input.text.toString().trim()
        if (message.isEmpty()) return
        if (onlineMode && (prefs.getString("api_key", "") ?: "").isBlank()) {
            editApiSettings()
            Toast.makeText(this, "Ampidiro aloha ny Gemini API Key.", Toast.LENGTH_LONG).show()
            return
        }
        if (!onlineMode && (modelPath.isBlank() || !File(modelPath).exists())) {
            Toast.makeText(this, "Ampidiro aloha ny modely GGUF ao amin'ny Model.", Toast.LENGTH_LONG).show()
            return
        }
        input.setText("")
        append("IANAO", message)
        val rules = prefs.getString("rules", "") ?: ""
        val role = when (mode) {
            "Coding" -> "You are a careful programming assistant. Explain code clearly."
            "Humanizer" -> "You are an offline writing editor. Improve clarity, flow, and natural readability while preserving the author's meaning and facts. Do not add fake mistakes, fabricate sources, or promise to bypass AI detectors. Return the revised text and a short note of important edits."
            else -> "You are a helpful conversational assistant."
        }
        val task = if (mode == "Humanizer") "Revise this text for clarity and natural readability:\n$message" else message
        val prompt = "$role\nUser rules: $rules\nUser: $task\nAssistant:"
        append("NINOH", if (onlineMode) "Mifandray amin'ny Gemini API..." else "Miasa offline...")
        worker.execute {
            val answer = try {
                if (onlineMode) callGeminiApi(prompt)
                else nativeGenerate(modelPath, prompt, 512).ifBlank { "Tsy nisy valiny navoakan'ny modely." }
            } catch (e: Exception) { "Nisy olana: ${e.message}" }
            append("NINOH", answer)
        }
    }

    private fun callGeminiApi(prompt: String): String {
        val key = prefs.getString("api_key", "") ?: throw IllegalStateException("Tsy mbola misy API Key.")
        val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/$apiModel:generateContent")
        val connection = endpoint.openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 20000
            connection.readTimeout = 60000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("x-goog-api-key", key)
            val payload = JSONObject().put("contents", JSONArray().put(
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            )).put("generationConfig", JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048))
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (status !in 200..299) {
                val detail = try { JSONObject(raw).optJSONObject("error")?.optString("message") } catch (_: Exception) { null }
                throw IllegalStateException("HTTP $status: ${detail ?: raw.take(250)}")
            }
            val parts = JSONObject(raw).optJSONArray("candidates")?.optJSONObject(0)
                ?.optJSONObject("content")?.optJSONArray("parts")
            return parts?.optJSONObject(0)?.optString("text").orEmpty().ifBlank { "Tsy nisy valiny navoakan'ny API." }
        } finally {
            connection.disconnect()
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
