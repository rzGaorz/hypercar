package io.github.hypercar.carui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class CarThemeMode(val label: String) {
    AUTO("自动"),
    LIGHT("白天"),
    DARK("暗夜"),
}

/**
 * 车机 UI 自己的偏好（与手机 App 的 SettingsStore 分开，避免车机设置污染手机侧）。
 */
object CarUiSettings {
    private const val PREFS = "car_ui_settings"

    private var prefs: android.content.SharedPreferences? = null

    var defaultMap: MapProvider by mutableStateOf(MapProvider.AMAP)
        private set
    var defaultMusicPackage: String by mutableStateOf("")
        private set
    var autoPlayOnConnect: Boolean by mutableStateOf(false)
        private set
    var projectionPackages: Set<String> by mutableStateOf(emptySet())
        private set
    var themeMode: CarThemeMode by mutableStateOf(CarThemeMode.AUTO)
        private set
    var wallpaper: CarWallpaper by mutableStateOf(CarWallpaper.GUANGYING)
        private set
    /**
     * 投屏期间把手机面板断电（scrcpy `-S` 同款），而不是按电源键。
     *
     * 2026-11-28 Mate60 实测：按电源键会让框架进入 `Asleep`，输入焦点被收回给
     * `NotificationShade`，地图/音乐这类第三方 Activity 变成 `NOT_FOCUSABLE`，
     * 注入的触摸直接被 InputDispatcher 丢弃（`dropReason: 1`），画面也停止渲染。
     * 面板断电不走休眠状态机，框架仍是 `Awake`，焦点保留，投屏内容照常。
     */
    var screenOffOnProjection: Boolean by mutableStateOf(false)
        private set
    /** 车机最近的日夜信号；null = 还没收到，自动主题回退到手机系统深色模式。 */
    var carNight: Boolean? by mutableStateOf(null)
        private set

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        defaultMap = MapApps.fromId(p.getString("default_map", MapProvider.AMAP.id))
        defaultMusicPackage = p.getString("default_music", "").orEmpty()
        autoPlayOnConnect = p.getBoolean("auto_play", false)
        projectionPackages = ProjectionApps.eligiblePackages(
            p.getStringSet("projection_packages", emptySet()).orEmpty(), context.packageName,
        ).toSet()
        themeMode = runCatching {
            CarThemeMode.valueOf(p.getString("theme_mode", CarThemeMode.AUTO.name)!!)
        }.getOrDefault(CarThemeMode.AUTO)
        wallpaper = CarWallpapers.fromId(p.getString("wallpaper", CarWallpaper.GUANGYING.id))
        screenOffOnProjection = p.getBoolean("screen_off_on_projection", false)
    }

    internal fun mapButtonPosition(): MapButtonPosition? {
        val p = prefs ?: return null
        if (!p.contains("map_buttons_x") || !p.contains("map_buttons_y")) return null
        return MapButtonPosition(p.getFloat("map_buttons_x", 0f), p.getFloat("map_buttons_y", 0f))
    }

    internal fun saveMapButtonPosition(position: MapButtonPosition) {
        prefs?.edit()?.putFloat("map_buttons_x", position.x)?.putFloat("map_buttons_y", position.y)?.apply()
    }

    fun updateDefaultMap(provider: MapProvider) {
        defaultMap = provider
        io.github.hypercar.navigation.AmapNavigation.clear()
        prefs?.edit()?.putString("default_map", provider.id)?.apply()
    }

    fun updateDefaultMusicPackage(packageName: String) {
        defaultMusicPackage = packageName
        prefs?.edit()?.putString("default_music", packageName)?.apply()
    }

    fun updateAutoPlayOnConnect(value: Boolean) {
        autoPlayOnConnect = value
        prefs?.edit()?.putBoolean("auto_play", value)?.apply()
    }

    fun updateProjectionPackage(packageName: String, enabled: Boolean) {
        val selected = if (enabled) projectionPackages + packageName else projectionPackages - packageName
        projectionPackages = selected
        prefs?.edit()?.putStringSet("projection_packages", selected)?.apply()
    }

    fun onCarNight(night: Boolean) {
        carNight = night
    }

    fun updateWallpaper(wallpaper: CarWallpaper) {
        this.wallpaper = wallpaper
        prefs?.edit()?.putString("wallpaper", wallpaper.id)?.apply()
    }

    fun updateScreenOffOnProjection(value: Boolean) {
        screenOffOnProjection = value
        prefs?.edit()?.putBoolean("screen_off_on_projection", value)?.apply()
    }

    fun updateThemeMode(mode: CarThemeMode) {
        themeMode = mode
        prefs?.edit()?.putString("theme_mode", mode.name)?.apply()
    }
}
