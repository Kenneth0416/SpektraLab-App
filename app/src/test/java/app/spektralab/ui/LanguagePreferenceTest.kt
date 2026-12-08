package app.spektralab.ui

import android.app.Application
import android.content.res.Configuration
import android.os.LocaleList
import androidx.core.os.LocaleListCompat
import app.spektralab.R
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LanguagePreferenceTest {
    private val context: Application
        get() = RuntimeEnvironment.getApplication()

    @Before
    fun clearPreferences() {
        context.getSharedPreferences("language", Application.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun defaultsToSystemAndPersistsEveryChoice() {
        assertEquals(AppLanguage.SYSTEM, LanguagePreferences(context).load())
        AppLanguage.entries.forEach { language ->
            LanguagePreferences(context).save(language)
            assertEquals(language, LanguagePreferences(context).load())
        }
    }

    @Test
    fun missingOrUnknownPreferenceFallsBackToSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStored("unknown"))
    }

    @Test
    fun manualChoicesMapToSupportedLocaleTags() {
        assertTrue(AppLanguage.SYSTEM.asLocaleList().isEmpty)
        assertEquals("en", AppLanguage.ENGLISH.asLocaleList().toLanguageTags())
        assertEquals("zh-Hans", AppLanguage.SIMPLIFIED_CHINESE.asLocaleList().toLanguageTags())
        assertEquals("zh-Hant", AppLanguage.TRADITIONAL_CHINESE.asLocaleList().toLanguageTags())
    }

    @Test
    fun resourcesResolveForEnglishAndChineseScriptsAndRegions() {
        assertEquals("Library", stringFor("en"))
        assertEquals("图库", stringFor("zh-CN"))
        assertEquals("图库", stringFor("zh-SG"))
        assertEquals("圖庫", stringFor("zh-TW"))
        assertEquals("圖庫", stringFor("zh-HK"))
        assertEquals("圖庫", stringFor("zh-Hant"))
        assertEquals("Library", stringFor("fr"))
    }

    @Test
    fun cameraAdjustmentDismissStringsResolveForEverySupportedLocale() {
        assertEquals("Done", stringFor("en", R.string.done))
        assertEquals("完成", stringFor("zh-CN", R.string.done))
        assertEquals("完成", stringFor("zh-SG", R.string.done))
        assertEquals("完成", stringFor("zh-TW", R.string.done))
        assertEquals("完成", stringFor("zh-HK", R.string.done))
        assertEquals("完成", stringFor("zh-Hant", R.string.done))
        assertEquals("完成", stringFor("zh-Hans", R.string.done))
        assertEquals("Done", stringFor("fr", R.string.done))

        assertEquals("Close adjustments", stringFor("en", R.string.close_adjustments))
        assertEquals("收起调整", stringFor("zh-CN", R.string.close_adjustments))
        assertEquals("收起调整", stringFor("zh-SG", R.string.close_adjustments))
        assertEquals("收起調整", stringFor("zh-TW", R.string.close_adjustments))
        assertEquals("收起調整", stringFor("zh-HK", R.string.close_adjustments))
        assertEquals("收起調整", stringFor("zh-Hant", R.string.close_adjustments))
        assertEquals("收起调整", stringFor("zh-Hans", R.string.close_adjustments))
        assertEquals("Close adjustments", stringFor("fr", R.string.close_adjustments))
    }

    @Test
    fun uxFixStringsResolveForEverySupportedLocale() {
        assertEquals("‹ Camera", stringFor("en", R.string.back_to_camera))
        assertEquals("‹ 相机", stringFor("zh-CN", R.string.back_to_camera))
        assertEquals("‹ 相机", stringFor("zh-SG", R.string.back_to_camera))
        assertEquals("‹ 相机", stringFor("zh-Hans", R.string.back_to_camera))
        assertEquals("‹ 相機", stringFor("zh-TW", R.string.back_to_camera))
        assertEquals("‹ 相機", stringFor("zh-HK", R.string.back_to_camera))
        assertEquals("‹ 相機", stringFor("zh-Hant", R.string.back_to_camera))
        assertEquals("‹ Camera", stringFor("fr", R.string.back_to_camera))

        assertEquals("Flash unavailable in RAW burst", stringFor("en", R.string.flash_disabled_raw_burst))
        assertEquals("多帧 RAW 不支持闪光灯", stringFor("zh-CN", R.string.flash_disabled_raw_burst))
        assertEquals("多帧 RAW 不支持闪光灯", stringFor("zh-Hans", R.string.flash_disabled_raw_burst))
        assertEquals("多幀 RAW 不支援閃光燈", stringFor("zh-TW", R.string.flash_disabled_raw_burst))
        assertEquals("多幀 RAW 不支援閃光燈", stringFor("zh-Hant", R.string.flash_disabled_raw_burst))
        assertEquals("Flash unavailable in RAW burst", stringFor("fr", R.string.flash_disabled_raw_burst))

        assertEquals("RAW not supported on this lens", stringFor("en", R.string.camera_raw_unsupported))
        assertEquals("当前镜头不支持 RAW", stringFor("zh-CN", R.string.camera_raw_unsupported))
        assertEquals("当前镜头不支持 RAW", stringFor("zh-Hans", R.string.camera_raw_unsupported))
        assertEquals("目前鏡頭不支援 RAW", stringFor("zh-TW", R.string.camera_raw_unsupported))
        assertEquals("目前鏡頭不支援 RAW", stringFor("zh-Hant", R.string.camera_raw_unsupported))
        assertEquals("RAW not supported on this lens", stringFor("fr", R.string.camera_raw_unsupported))

        assertEquals("Remove 3 item(s) from lightbox?", stringFor("en", R.string.remove_confirm_title, 3))
        assertEquals("从灯箱移除 3 项？", stringFor("zh-CN", R.string.remove_confirm_title, 3))
        assertEquals("从灯箱移除 3 项？", stringFor("zh-Hans", R.string.remove_confirm_title, 3))
        assertEquals("從燈箱移除 3 項？", stringFor("zh-TW", R.string.remove_confirm_title, 3))
        assertEquals("從燈箱移除 3 項？", stringFor("zh-Hant", R.string.remove_confirm_title, 3))
        assertEquals("Remove 3 item(s) from lightbox?", stringFor("fr", R.string.remove_confirm_title, 3))

        assertEquals(
            "Film edits for these items will be cleared. Original files in your gallery are not affected.",
            stringFor("en", R.string.remove_confirm_body),
        )
        assertEquals(
            "这些项目的胶片调整会被清除，相册原片不受影响。",
            stringFor("zh-CN", R.string.remove_confirm_body),
        )
        assertEquals(
            "这些项目的胶片调整会被清除，相册原片不受影响。",
            stringFor("zh-Hans", R.string.remove_confirm_body),
        )
        assertEquals(
            "這些項目的膠片調整會被清除，相簿原片不受影響。",
            stringFor("zh-TW", R.string.remove_confirm_body),
        )
        assertEquals(
            "這些項目的膠片調整會被清除，相簿原片不受影響。",
            stringFor("zh-Hant", R.string.remove_confirm_body),
        )
        assertEquals(
            "Film edits for these items will be cleared. Original files in your gallery are not affected.",
            stringFor("fr", R.string.remove_confirm_body),
        )
    }

    private fun stringFor(tag: String, resId: Int = R.string.library_title, vararg args: Any): String {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocales(LocaleList.forLanguageTags(tag))
        val localized = context.createConfigurationContext(configuration)
        return if (args.isEmpty()) localized.getString(resId) else localized.getString(resId, *args)
    }
}
