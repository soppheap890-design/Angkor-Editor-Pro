package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.model.AudioTrackConfig
import com.example.model.ColorAdjustments
import com.example.model.ColorFilterPreset
import com.example.model.CropAspect
import com.example.model.EditorProject
import com.example.model.FontWeightOption
import com.example.model.ImageLayerItem
import com.example.model.TextAlignOption
import com.example.model.TextEntranceAnim
import com.example.model.TextExitAnim
import com.example.model.TextFontOption
import com.example.model.TextLayerItem
import com.example.model.TextLoopAnim
import com.example.model.TransitionPreset
import com.example.model.VideoClipItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Entity(tableName = "editor_projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val title: String,
    val clipCount: Int,
    val totalDurationMs: Long,
    val updatedAtMillis: Long,
    val payloadJson: String
)

@Dao
interface ProjectDao {
    @Query("SELECT * FROM editor_projects ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ProjectEntity)

    @Query("DELETE FROM editor_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Database(entities = [ProjectEntity::class], version = 3, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "angkor_editor.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class ProjectRepository(private val dao: ProjectDao) {

    val projects: Flow<List<EditorProject>> = dao.observeAll().map { entities ->
        entities.mapNotNull { runCatching { decodeProject(it.payloadJson) }.getOrNull() }
    }

    suspend fun saveProject(project: EditorProject) = withContext(Dispatchers.IO) {
        val updated = project.copy(updatedAtMillis = System.currentTimeMillis())
        dao.upsert(
            ProjectEntity(
                id = updated.id,
                title = updated.title,
                clipCount = updated.clips.size,
                totalDurationMs = updated.totalDurationMs,
                updatedAtMillis = updated.updatedAtMillis,
                payloadJson = encodeProject(updated)
            )
        )
    }

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    private fun encodeProject(p: EditorProject): String {
        val root = JSONObject().apply {
            put("id", p.id)
            put("title", p.title)
            put("filter", p.filterPreset.name)
            put("transition", p.transitionPreset.name)
            put("updatedAtMillis", p.updatedAtMillis)
            put("adj", JSONObject().apply {
                put("brightness", p.colorAdjustments.brightness.toDouble())
                put("contrast", p.colorAdjustments.contrast.toDouble())
                put("saturation", p.colorAdjustments.saturation.toDouble())
            })
            put("audio", JSONObject().apply {
                put("bgmUri", p.audioConfig.bgmUriString ?: "")
                put("bgmName", p.audioConfig.bgmName)
                put("bgmVol", p.audioConfig.bgmVolume.toDouble())
                put("vidVol", p.audioConfig.videoVolume.toDouble())
                put("voicePath", p.audioConfig.voiceoverPath ?: "")
                put("voiceVol", p.audioConfig.voiceoverVolume.toDouble())
                put("extractOnly", p.audioConfig.extractAudioOnly)
            })
            put("clips", JSONArray().apply {
                p.clips.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("uri", c.uriString)
                        put("name", c.displayName)
                        put("dur", c.durationMs)
                        put("start", c.trimStartMs)
                        put("end", c.trimEndMs)
                        put("speed", c.speed.toDouble())
                        put("vol", c.volume.toDouble())
                        put("muted", c.muted)
                        put("rot", c.rotationDegrees)
                        put("crop", c.cropAspect.name)
                    })
                }
            })
            put("texts", JSONArray().apply {
                p.textLayers.forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("text", t.text)
                        put("font", t.fontOption.name)
                        put("customPath", t.customFontPath ?: "")
                        put("customName", t.customFontName ?: "")
                        put("weight", t.fontWeight.name)
                        put("size", t.fontSizeSp.toDouble())
                        put("color", t.colorLong)
                        put("grad", t.useGradient)
                        put("gradEnd", t.gradientEndLong)
                        put("bg", t.backgroundLong)
                        put("stroke", t.strokeLong)
                        put("strokeOn", t.strokeEnabled)
                        put("shadowOn", t.shadowEnabled)
                        put("spacing", t.letterSpacingSp.toDouble())
                        put("lineH", t.lineHeightMultiplier.toDouble())
                        put("align", t.alignment.name)
                        put("opacity", t.opacity.toDouble())
                        put("rot", t.rotationDegrees.toDouble())
                        put("xf", t.xFraction.toDouble())
                        put("yf", t.yFraction.toDouble())
                        put("start", t.startMs)
                        put("end", t.endMs)
                        put("inAnim", t.entranceAnim.name)
                        put("outAnim", t.exitAnim.name)
                        put("loopAnim", t.loopAnim.name)
                    })
                }
            })
            put("images", JSONArray().apply {
                p.imageLayers.forEach { img ->
                    put(JSONObject().apply {
                        put("id", img.id)
                        put("uri", img.uriString ?: "")
                        put("emoji", img.stickerEmoji ?: "")
                        put("opacity", img.opacity.toDouble())
                        put("scale", img.scale.toDouble())
                        put("rot", img.rotationDegrees.toDouble())
                        put("xf", img.xFraction.toDouble())
                        put("yf", img.yFraction.toDouble())
                        put("start", img.startMs)
                        put("end", img.endMs)
                        put("border", img.hasBorder)
                        put("shadow", img.hasShadow)
                        put("loopAnim", img.loopAnim.name)
                    })
                }
            })
        }
        return root.toString()
    }

    private fun decodeProject(raw: String): EditorProject {
        val root = JSONObject(raw)
        val adjObj = root.optJSONObject("adj")
        val audioObj = root.optJSONObject("audio")
        val clipsArr = root.optJSONArray("clips") ?: JSONArray()
        val textsArr = root.optJSONArray("texts") ?: JSONArray()
        val imgsArr = root.optJSONArray("images") ?: JSONArray()

        val clips = buildList {
            for (i in 0 until clipsArr.length()) {
                val o = clipsArr.getJSONObject(i)
                add(
                    VideoClipItem(
                        id = o.getString("id"),
                        uriString = o.getString("uri"),
                        displayName = o.optString("name", "Clip"),
                        durationMs = o.optLong("dur", 5000L),
                        trimStartMs = o.optLong("start", 0L),
                        trimEndMs = o.optLong("end", 5000L),
                        speed = o.optDouble("speed", 1.0).toFloat(),
                        volume = o.optDouble("vol", 1.0).toFloat(),
                        muted = o.optBoolean("muted", false),
                        rotationDegrees = o.optInt("rot", 0),
                        cropAspect = enumOrDefault(o.optString("crop"), CropAspect.ORIGINAL)
                    )
                )
            }
        }
        val texts = buildList {
            for (i in 0 until textsArr.length()) {
                val o = textsArr.getJSONObject(i)
                add(
                    TextLayerItem(
                        id = o.getString("id"),
                        text = o.optString("text", ""),
                        fontOption = enumOrDefault(o.optString("font"), TextFontOption.KANTUMRUY),
                        customFontPath = o.optString("customPath").ifBlank { null },
                        customFontName = o.optString("customName").ifBlank { null },
                        fontWeight = enumOrDefault(o.optString("weight"), FontWeightOption.BOLD),
                        fontSizeSp = o.optDouble("size", 28.0).toFloat(),
                        colorLong = o.optLong("color", 0xFFFFFFFF),
                        useGradient = o.optBoolean("grad", false),
                        gradientEndLong = o.optLong("gradEnd", 0xFFFF304F),
                        backgroundLong = o.optLong("bg", 0x00000000),
                        strokeLong = o.optLong("stroke", 0xFF08090D),
                        strokeEnabled = o.optBoolean("strokeOn", true),
                        shadowEnabled = o.optBoolean("shadowOn", true),
                        letterSpacingSp = o.optDouble("spacing", 0.0).toFloat(),
                        lineHeightMultiplier = o.optDouble("lineH", 1.2).toFloat(),
                        alignment = enumOrDefault(o.optString("align"), TextAlignOption.CENTER),
                        opacity = o.optDouble("opacity", 1.0).toFloat(),
                        rotationDegrees = o.optDouble("rot", 0.0).toFloat(),
                        xFraction = o.optDouble("xf", 0.5).toFloat(),
                        yFraction = o.optDouble("yf", 0.78).toFloat(),
                        startMs = o.optLong("start", 0L),
                        endMs = o.optLong("end", 5000L),
                        entranceAnim = enumOrDefault(o.optString("inAnim"), TextEntranceAnim.FADE_IN),
                        exitAnim = enumOrDefault(o.optString("outAnim"), TextExitAnim.FADE_OUT),
                        loopAnim = enumOrDefault(o.optString("loopAnim"), TextLoopAnim.NONE)
                    )
                )
            }
        }
        val images = buildList {
            for (i in 0 until imgsArr.length()) {
                val o = imgsArr.getJSONObject(i)
                add(
                    ImageLayerItem(
                        id = o.getString("id"),
                        uriString = o.optString("uri").ifBlank { null },
                        stickerEmoji = o.optString("emoji").ifBlank { null },
                        opacity = o.optDouble("opacity", 1.0).toFloat(),
                        scale = o.optDouble("scale", 1.0).toFloat(),
                        rotationDegrees = o.optDouble("rot", 0.0).toFloat(),
                        xFraction = o.optDouble("xf", 0.5).toFloat(),
                        yFraction = o.optDouble("yf", 0.35).toFloat(),
                        startMs = o.optLong("start", 0L),
                        endMs = o.optLong("end", 5000L),
                        hasBorder = o.optBoolean("border", false),
                        hasShadow = o.optBoolean("shadow", true),
                        loopAnim = enumOrDefault(o.optString("loopAnim"), TextLoopAnim.NONE)
                    )
                )
            }
        }

        return EditorProject(
            id = root.getString("id"),
            title = root.optString("title", "Angkor Project"),
            clips = clips,
            textLayers = texts,
            imageLayers = images,
            audioConfig = if (audioObj == null) AudioTrackConfig() else AudioTrackConfig(
                bgmUriString = audioObj.optString("bgmUri").ifBlank { null },
                bgmName = audioObj.optString("bgmName", ""),
                bgmVolume = audioObj.optDouble("bgmVol", 0.7).toFloat(),
                videoVolume = audioObj.optDouble("vidVol", 1.0).toFloat(),
                voiceoverPath = audioObj.optString("voicePath").ifBlank { null },
                voiceoverVolume = audioObj.optDouble("voiceVol", 1.0).toFloat(),
                extractAudioOnly = audioObj.optBoolean("extractOnly", false)
            ),
            filterPreset = enumOrDefault(root.optString("filter"), ColorFilterPreset.NORMAL),
            transitionPreset = enumOrDefault(root.optString("transition"), TransitionPreset.CROSSFADE),
            colorAdjustments = if (adjObj == null) ColorAdjustments() else ColorAdjustments(
                brightness = adjObj.optDouble("brightness", 0.0).toFloat(),
                contrast = adjObj.optDouble("contrast", 1.0).toFloat(),
                saturation = adjObj.optDouble("saturation", 1.0).toFloat()
            ),
            updatedAtMillis = root.optLong("updatedAtMillis", System.currentTimeMillis())
        )
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback
}
