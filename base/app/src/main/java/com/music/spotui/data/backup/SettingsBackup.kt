/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * The backup of SUNAA's settings, written for the transplanted ArchiveTune "Backup and restore"
 * page. ArchiveTune saves a Room database of its own; SUNAA keeps everything in
 * SharedPreferences, so a backup is every preference file of the app, its values kept with their
 * type, in one JSON document. Keys that hold credentials are never written.
 */

package com.music.spotui.data.backup

import android.content.Context
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.File

/**
 * Reads and writes the app's settings as one JSON file.
 *
 * A backup holds the files of `shared_prefs` (settings, equalizer, library choices, update
 * state...) with their keys and typed values. Downloads, accounts and sign-in data are not in it.
 */
object SettingsBackup {
    /** Marks the file as ours, so a random JSON file is refused at restore. */
    // The schema name stays as it was: backups written before the rename still restore.
    const val SCHEMA = "revera-settings-backup"

    /** Bumped when the layout of the file changes; an older file is refused, not guessed at. */
    const val VERSION = 1

    private const val PREFS_DIR = "shared_prefs"

    /** Keys that hold credentials (tokens, cookies, passwords): never written, never restored. */
    private val SECRET_PARTS = listOf("token", "secret", "password", "cookie", "session", "credential", "authorization")

    /** Exact key names that hold credential material but no word a part can catch. */
    private val SECRET_KEYS = setOf("key", "sp_dc", "sp_key", "sp_t")

    /**
     * Files that hold no setting: the offline encryption key (the wrapped file key of
     * [com.music.spotui.data.offline.OfflineCrypto]) is credential material, not a preference.
     */
    private val EXCLUDED_FILES = setOf("offline_crypto")

    /** A validated backup, ready to be restored. */
    class Parsed internal constructor(internal val files: Map<String, Map<String, PrefValue>>) {
        val fileCount: Int get() = files.size
        val keyCount: Int get() = files.values.sumOf { it.size }
    }

    internal class PrefValue(val type: String, val value: Any)

    /** Writes every preference file of the app to a JSON document (one string). */
    suspend fun export(context: Context): String = withContext(Dispatchers.IO) {
        val dir = File(context.applicationContext.dataDir, PREFS_DIR)
        val files = JSONObject()
        dir.listFiles { file -> file.isFile && file.name.endsWith(".xml") }
            ?.sortedBy { it.name }
            ?.forEach { file ->
                val name = file.name.removeSuffix(".xml")
                val values = readPreferences(file)
                if (values.length() > 0) files.put(name, values)
            }
        JSONObject()
            .put("schema", SCHEMA)
            .put("version", VERSION)
            .put("app", app.myspoti.engine.BuildConfig.VERSION_NAME)
            .put("createdAt", System.currentTimeMillis())
            .put("files", files)
            .toString(2)
    }

    /**
     * Reads a backup file and checks it: our schema, a version this build knows, and a map of
     * preference files with typed values. Anything else is an error with a message for the user.
     */
    fun validate(json: String): Result<Parsed> = runCatching {
        val root = runCatching { JSONObject(json) }
            .getOrElse { error("not a SUNAA settings backup") }
        require(root.optString("schema") == SCHEMA) { "not a SUNAA settings backup" }
        val version = root.optInt("version", -1)
        require(version == VERSION) { "backup version $version is not supported" }
        val filesJson = root.optJSONObject("files") ?: error("the backup holds no settings")
        val files = linkedMapOf<String, Map<String, PrefValue>>()
        val names = filesJson.keys()
        while (names.hasNext()) {
            val name = names.next()
            // Only a plain preference file name, so the restore cannot write anywhere else.
            require(name.matches(Regex("[A-Za-z0-9_.-]{1,80}"))) { "bad file name in the backup" }
            if (name in EXCLUDED_FILES) continue
            val entries = filesJson.optJSONObject(name) ?: continue
            val values = linkedMapOf<String, PrefValue>()
            val keys = entries.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                // A hand-made file cannot write a credential back either.
                if (isSecret(key)) continue
                val entry = entries.optJSONObject(key) ?: continue
                val type = entry.optString("t")
                val value: Any = when (type) {
                    "b" -> entry.getBoolean("v")
                    "i" -> entry.getInt("v")
                    "l" -> entry.getLong("v")
                    "f" -> entry.getDouble("v").toFloat()
                    "s" -> entry.getString("v")
                    "ss" -> {
                        val array = entry.getJSONArray("v")
                        (0 until array.length()).map { array.getString(it) }
                    }
                    else -> continue
                }
                values[key] = PrefValue(type, value)
            }
            if (values.isNotEmpty()) files[name] = values
        }
        require(files.isNotEmpty()) { "the backup holds no settings" }
        Parsed(files)
    }

    /**
     * Writes the values of [parsed] back into the app's preference files. Returns how many
     * settings were written. A running screen keeps the values it read until the app restarts.
     *
     * A file that cannot be written stops the restore and the error is passed on: the files
     * before it stay written (there is no rollback), so the caller must not report success.
     */
    suspend fun restore(context: Context, parsed: Parsed): Int = withContext(Dispatchers.IO) {
        var written = 0
        parsed.files.forEach { (name, values) ->
            val prefs = context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)
            val editor = prefs.edit()
            values.forEach { (key, value) ->
                when (value.type) {
                    "b" -> editor.putBoolean(key, value.value as Boolean)
                    "i" -> editor.putInt(key, value.value as Int)
                    "l" -> editor.putLong(key, value.value as Long)
                    "f" -> editor.putFloat(key, value.value as Float)
                    "s" -> editor.putString(key, value.value as String)
                    "ss" -> editor.putStringSet(key, (value.value as List<*>).mapNotNull { it as? String }.toSet())
                }
                written++
            }
            // commit, not apply: the caller reports success only when the values are on disk.
            if (!editor.commit()) error("could not write $name")
        }
        written
    }

    private fun readPreferences(file: File): JSONObject {
        val values = JSONObject()
        runCatching {
            val parser = Xml.newPullParser()
            file.inputStream().use { parser.setInput(it, null) }
            var event = parser.eventType
            var set: MutableSet<String>? = null
            var setName: String? = null
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "boolean", "int", "long", "float", "string" -> {
                            val tag = parser.name
                            val name = parser.getAttributeValue(null, "name") ?: ""
                            val text = parser.nextText()
                            if (set != null && tag == "string") {
                                set.add(text)
                            } else if (name.isNotBlank() && !isSecret(name)) {
                                when (tag) {
                                    "boolean" -> values.put(name, typed("b", text.toBoolean()))
                                    "int" -> values.put(name, typed("i", text.toIntOrNull() ?: 0))
                                    "long" -> values.put(name, typed("l", text.toLongOrNull() ?: 0L))
                                    "float" -> values.put(name, typed("f", text.toFloatOrNull() ?: 0f))
                                    else -> values.put(name, typed("s", text))
                                }
                            }
                        }
                        "set" -> {
                            setName = parser.getAttributeValue(null, "name")
                            set = linkedSetOf()
                        }
                    }
                    XmlPullParser.END_TAG -> if (parser.name == "set") {
                        val name = setName
                        val read = set
                        if (name != null && read != null && name.isNotBlank() && !isSecret(name)) {
                            values.put(name, JSONObject().put("t", "ss").put("v", JSONArray(read.toList())))
                        }
                        set = null
                        setName = null
                    }
                }
                event = parser.next()
            }
        }
        return values
    }

    private fun typed(type: String, value: Any): JSONObject = JSONObject().put("t", type).put("v", value)

    private fun isSecret(key: String): Boolean {
        val lower = key.lowercase()
        return lower in SECRET_KEYS || SECRET_PARTS.any { lower.contains(it) }
    }
}
