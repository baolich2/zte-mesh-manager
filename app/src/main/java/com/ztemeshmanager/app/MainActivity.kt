package com.ztemeshmanager.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.ClipboardManager
import android.content.ClipData
import android.content.ContentValues
import android.provider.MediaStore
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var dashboard: WebView
    private var pendingDonateAsset: String? = null
    private val donateSaveRequestCode = 7314
    private val handler = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    // Keep LAN/DNS reads responsive instead of queueing behind long topology/login work.
    private val localNetworkIo = Executors.newFixedThreadPool(2)
    @Volatile private var busy = false
    @Volatile private var localNetworkBusy = false
    @Volatile private var dnsBusy = false
    @Volatile private var lanManagementBusy = false
    @Volatile private var authInProgress = false
    @Volatile private var rebootInProgress = false
    @Volatile private var rebootRecoveryActive = false
    @Volatile private var rebootRecoveryStartedAt = 0L
    private val rebootRecoveryPoll = object : Runnable {
        override fun run() {
            if (!rebootRecoveryActive || isFinishing) return
            val elapsed = System.currentTimeMillis() - rebootRecoveryStartedAt
            if (elapsed >= 5 * 60 * 1000L) {
                rebootRecoveryActive = false
                rebootInProgress = false
                runOnUiThread {
                    getSharedPreferences("zte", MODE_PRIVATE).edit()
                        .putString("auto_status", "Router chưa phản hồi sau 5 phút · hãy thử kết nối lại")
                        .apply()
                    refreshSnapshotUi()
                    Toast.makeText(this@MainActivity, "Router chưa phản hồi. Bạn có thể thử kết nối lại.", Toast.LENGTH_LONG).show()
                }
                return
            }
            io.execute {
                val prefs = getSharedPreferences("zte", MODE_PRIVATE)
                val base = prefs.getString("router", RouterDefaults.urlFor(prefs.getString("router_model", RouterDefaults.HV3601P)))
                    ?: RouterDefaults.urlFor(prefs.getString("router_model", RouterDefaults.HV3601P))
                val model = prefs.getString("router_model", RouterDefaults.HV3601P) ?: RouterDefaults.HV3601P
                val reachable = try { ZteApiClient(base, model).isRouterReachable() } catch (_: Exception) { false }
                if (reachable && rebootRecoveryActive) {
                    runOnUiThread {
                        prefs.edit().putString("auto_status", "Router đã hoạt động trở lại · đang đăng nhập và đồng bộ…").apply()
                        refreshSnapshotUi()
                        attemptSecureAutoLogin()
                    }
                } else if (rebootRecoveryActive) {
                    handler.postDelayed(this, 10_000L)
                }
            }
        }
    }
    private val uiLanguage: String by lazy {
        getSharedPreferences("zte", MODE_PRIVATE).getString("ui_language", "vi") ?: "vi"
    }
    private fun tr(vi: String, en: String, zh: String): String = when (uiLanguage) {
        "en" -> en
        "zh-CN" -> zh
        else -> vi
    }

    private fun refreshIntervalMs(): Long {
        val seconds = getSharedPreferences("zte", MODE_PRIVATE)
            .getInt("refresh_interval_seconds", 240).coerceIn(10, 3600)
        return seconds * 1000L
    }
    private val refreshTask = object : Runnable {
        override fun run() {
            if (isFinishing) return
            if (rebootRecoveryActive) {
                handler.postDelayed(this, 10_000L)
                return
            }
            refreshFromRouter()
            handler.postDelayed(this, refreshIntervalMs())
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dashboard = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = false
            webViewClient = WebViewClient()
            webChromeClient = WebChromeClient()
            addJavascriptInterface(DashboardBridge(), "AndroidApp")
        }
        val root = FrameLayout(this)
        root.addView(dashboard, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)
        dashboard.loadUrl("file:///android_asset/index.html")
        val prefs = getSharedPreferences("zte", MODE_PRIVATE)
        // First launch is configured inside the WebView's combined Language + Router
        // setup screen. Existing installations keep their saved model and go straight
        // to Dashboard without seeing the onboarding screen again.
        if (!prefs.getString("router_model", null).isNullOrBlank()) {
            startForSelectedRouter()
        }
    }


    private fun startForSelectedRouter() {
        val prefs = getSharedPreferences("zte", MODE_PRIVATE)
        val model = prefs.getString("router_model", RouterDefaults.HV3601P)
        ZteSession.routerUrl = prefs.getString("router", RouterDefaults.urlFor(model)) ?: RouterDefaults.urlFor(model)
        clearSnapshot(if (model == "F6601P_VT9310P2N7") "Đang khởi tạo hồ sơ F6601P · kiểm tra phiên và đồng bộ dữ liệu…" else "Đang kiểm tra phiên Router…")
        attemptSecureAutoLogin()
    }

    private fun showRouterModelPicker(firstRun: Boolean) {
        val labels = arrayOf(
            "ZTE HV3601P · v9.3 · firmware FPT",
            "ZTE F6601P · VT9.3.10P2N7"
        )
        val prefs = getSharedPreferences("zte", MODE_PRIVATE)
        val current = if (prefs.getString("router_model", "HV3601P_V93_FPT") == "F6601P_VT9310P2N7") 1 else 0
        AlertDialog.Builder(this)
            .setTitle(if (firstRun) tr("Chọn loại Router", "Select Router model", "选择路由器型号") else tr("Loại Router đang sử dụng", "Current Router model", "当前使用的路由器型号"))
            .setSingleChoiceItems(labels, if (firstRun) -1 else current) { dialog, which ->
                val selected = if (which == 1) "F6601P_VT9310P2N7" else "HV3601P_V93_FPT"
                val old = prefs.getString("router_model", null)
                if (old == selected) {
                    dialog.dismiss()
                } else if (firstRun) {
                    prefs.edit().putString("router_model", selected)
                        .putString("router", RouterDefaults.urlFor(selected)).apply()
                    dialog.dismiss()
                    startForSelectedRouter()
                } else {
                    AlertDialog.Builder(this)
                        .setTitle(tr("Xác nhận đổi Router", "Confirm Router Change", "确认切换路由器"))
                        .setMessage(tr(
                            "Ứng dụng sẽ đóng phiên hiện tại, làm mới Dashboard và mở lại theo cấu hình đã chọn. Thông tin đăng nhập đã lưu không bị xóa.",
                            "The app will close the current session, refresh the Dashboard, and restart using the selected configuration. Saved login credentials will not be deleted.",
                            "应用将关闭当前会话、刷新 Dashboard，并按照所选配置重新启动。已保存的登录信息不会被删除。"
                        ))
                        .setNegativeButton(tr("Hủy", "Cancel", "取消"), null)
                        .setPositiveButton(tr("Đổi và khởi động lại", "Switch & Restart", "切换并重启")) { _, _ ->
                            val oldUrl = prefs.getString("router", RouterDefaults.urlFor(old))
                            val edit = prefs.edit().putString("router_model", selected)
                            // Move only a model-default address; preserve a manually configured custom URL.
                            if (oldUrl.isNullOrBlank() || RouterDefaults.isDefaultUrl(oldUrl, old)) {
                                edit.putString("router", RouterDefaults.urlFor(selected))
                            }
                            edit.remove("snapshot_json").remove("snapshot").remove("snapshot_time")
                                .putBoolean("snapshot_stale", false).apply()
                            ZteSession.client = null
                            ZteSession.authenticated = false
                            val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                            startActivity(intent)
                            finish()
                        }.showZteStyled()
                    dialog.dismiss()
                }
            }
            .setNegativeButton(if (firstRun) tr("Thoát", "Exit", "退出") else tr("Đóng", "Close", "关闭")) { _, _ -> if (firstRun) finish() }
            .setCancelable(!firstRun)
            .showZteStyled()
    }

    private fun clearSnapshot(status: String) {
        getSharedPreferences("zte", MODE_PRIVATE).edit()
            .remove("snapshot_json")
            .remove("snapshot")
            .remove("snapshot_time")
            .remove("router_info_json")
            .putBoolean("snapshot_stale", false)
            .putString("auto_status", status)
            .apply()
    }

    private fun stamp(): String =
        SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(Date())

    private fun attemptSecureAutoLogin() {
        if (ZteSession.authenticated || authInProgress) return
        val saved = CredentialVault.load(this)
        if (saved == null) {
            clearSnapshot("Không có thông tin đăng nhập đã lưu · cần đăng nhập thủ công")
            if (rebootRecoveryActive) {
                rebootRecoveryActive = false
                rebootInProgress = false
            }
            refreshSnapshotUi()
            return
        }
        authInProgress = true
        var autoLoginSucceeded = false
        clearSnapshot(if (rebootRecoveryActive) "Router đã phản hồi · đang đăng nhập lại…" else "Đang tự đăng nhập và đồng bộ Router…")
        refreshSnapshotUi()
        val base = getSharedPreferences("zte", MODE_PRIVATE)
            .getString("router", RouterDefaults.urlFor(getSharedPreferences("zte", MODE_PRIVATE).getString("router_model", RouterDefaults.HV3601P)))
            ?: RouterDefaults.urlFor(getSharedPreferences("zte", MODE_PRIVATE).getString("router_model", RouterDefaults.HV3601P))
        io.execute {
            try {
                val modelKey = getSharedPreferences("zte", MODE_PRIVATE).getString("router_model", "HV3601P_V93_FPT") ?: "HV3601P_V93_FPT"
                val client = ZteApiClient(base, modelKey)
                client.login(saved.first, saved.second)
                val fresh = client.readMesh()
                val routerInfo = try { client.readRouterInfo() } catch (e: Exception) {
                    JSONObject().put("error", e.message ?: "Router Information không khả dụng (${e.javaClass.simpleName})")
                }
                val prefs = getSharedPreferences("zte", MODE_PRIVATE)
                val newMac = fresh.optString("controllerMac").uppercase().filter { it.isLetterOrDigit() }
                val stamp = stamp()
                prefs.edit()
                    .putString("snapshot_json", fresh.toString())
                    .putString("router_info_json", routerInfo.toString())
                    .putString("snapshot_time", stamp)
                    .putLong("last_sync_epoch", System.currentTimeMillis())
                    .putString("router_controller_mac", newMac)
                    .putString("auto_status", "Tự đăng nhập thành công · dữ liệu vừa đồng bộ")
                    .putBoolean("snapshot_stale", false)
                    .apply()
                ZteSession.client = client
                ZteSession.routerUrl = base
                ZteSession.authenticated = true
                autoLoginSucceeded = true
            } catch (e: Exception) {
                ZteSession.authenticated = false
                ZteSession.client = null
                val reason = e.message ?: "UNKNOWN_ERROR"
                // Keep credentials for network/session/topology failures; clear only on
                // an explicit Router authentication rejection.
                if (reason.startsWith("AUTH_REJECTED:")) CredentialVault.clear(this)
                clearSnapshot(if (reason.startsWith("AUTH_REJECTED:"))
                    "Tự đăng nhập thất bại: sai tài khoản hoặc mật khẩu"
                else "Chưa hoàn tất tự đăng nhập (có thể lỗi phiên/mạng/Topology): $reason")
            } finally {
                authInProgress = false
                if (rebootRecoveryActive && autoLoginSucceeded) {
                    rebootRecoveryActive = false
                    rebootInProgress = false
                } else if (rebootRecoveryActive) {
                    handler.postDelayed(rebootRecoveryPoll, 10_000L)
                }
                runOnUiThread {
                    if (!isFinishing) {
                        refreshSnapshotUi()
                        if (autoLoginSucceeded && !isFinishing) {
                            handler.removeCallbacks(refreshTask)
                            handler.postDelayed(refreshTask, refreshIntervalMs())
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(refreshTask)
        val prefs = getSharedPreferences("zte", MODE_PRIVATE)
        if (prefs.getBoolean("navigate_dashboard_after_login", false)) {
            prefs.edit().putBoolean("navigate_dashboard_after_login", false).apply()
            dashboard.post { dashboard.evaluateJavascript("if(window.showPage)showPage('home');", null) }
        }
        // Resume must respect the configured sync interval. Returning from Home or
        // another Activity does not itself justify a Router request or a new login.
        // AdminActivity writes last_sync_epoch after its successful login/read, so this
        // also avoids immediately repeating that fresh read when returning from login.
        if (rebootRecoveryActive) {
            handler.removeCallbacks(rebootRecoveryPoll)
            handler.postDelayed(rebootRecoveryPoll, 1_000L)
            return
        }
        val interval = refreshIntervalMs()
        val lastSync = prefs.getLong("last_sync_epoch", 0L)
        val elapsed = if (lastSync > 0L) (System.currentTimeMillis() - lastSync).coerceAtLeast(0L) else interval
        val remaining = (interval - elapsed).coerceAtLeast(0L)
        if (ZteSession.authenticated && !authInProgress && remaining == 0L) {
            refreshFromRouter()
            handler.postDelayed(refreshTask, interval)
        } else {
            handler.postDelayed(refreshTask, if (ZteSession.authenticated) remaining else interval)
        }
    }

    override fun onPause() {
        handler.removeCallbacks(refreshTask)
        super.onPause()
    }

    private fun refreshFromRouter() {
        if (authInProgress || busy || !ZteSession.authenticated) {
            runOnUiThread { if (!isFinishing) refreshSnapshotUi() }
            return
        }
        val client = ZteSession.client
        if (client == null) {
            ZteSession.authenticated = false
            clearSnapshot("Chưa có phiên Router")
            refreshSnapshotUi()
            return
        }
        val prefs = getSharedPreferences("zte", MODE_PRIVATE)
        // AdminActivity already performed a full read immediately before returning here.
        val lastSync = prefs.getLong("last_sync_epoch", 0L)
        if (System.currentTimeMillis() - lastSync in 0..10_000L) {
            refreshSnapshotUi()
            return
        }
        busy = true
        io.execute {
            try {
                val data = client.readMesh()
                val routerInfo = try { client.readRouterInfo() } catch (e: Exception) {
                    JSONObject().put("error", e.message ?: "Router Information không khả dụng (${e.javaClass.simpleName})")
                }
                val stamp = stamp()
                prefs.edit()
                    .putString("snapshot_json", data.toString())
                    .putString("router_info_json", routerInfo.toString())
                    .putString("snapshot_time", stamp)
                    .putLong("last_sync_epoch", System.currentTimeMillis())
                    .putString("auto_status", "Online · dữ liệu vừa đồng bộ")
                    .putBoolean("snapshot_stale", false)
                    .apply()
            } catch (e: Exception) {
                val message = e.message ?: "lỗi không rõ"
                if (message.contains("SessionTimeout", ignoreCase = true)) {
                    // A stale session is not an online router. Clear the old view and re-authenticate once.
                    ZteSession.authenticated = false
                    ZteSession.client = null
                    clearSnapshot("Phiên Router hết hạn · đang thử đăng nhập lại…")
                } else {
                    // Keep a truthful empty state rather than showing an old snapshot as live.
                    clearSnapshot("Không đồng bộ được Router: $message")
                }
            } finally {
                busy = false
                runOnUiThread {
                    if (!isFinishing) {
                        refreshSnapshotUi()
                        if (!ZteSession.authenticated && !authInProgress) attemptSecureAutoLogin()
                    }
                }
            }
        }
    }

    inner class DashboardBridge {
        @JavascriptInterface fun getAppVersion(): String =
            packageManager.getPackageInfo(packageName, 0).versionName?.let { "v$it" } ?: ""

        @JavascriptInterface fun saveDonateQr(method: String) {
            val asset = when (method.lowercase(Locale.ROOT)) {
                "vcb" -> "donate-vietcombank-qr.png"
                "momo" -> "donate-momo-qr.png"
                else -> return
            }
            runOnUiThread {
                pendingDonateAsset = asset
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/png"
                    putExtra(Intent.EXTRA_TITLE, asset)
                }
                startActivityForResult(intent, donateSaveRequestCode)
            }
        }
        @JavascriptInterface fun copyToClipboard(value: String) {
            runOnUiThread {
                val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("ZTE Mesh Manager", value))
                Toast.makeText(this@MainActivity, "Đã sao chép", Toast.LENGTH_SHORT).show()
            }
        }
        @JavascriptInterface fun openProjectGithub() {
            runOnUiThread {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/baolich2/zte-mesh-manager")))
            }
        }
        @JavascriptInterface fun openAdmin() {
            runOnUiThread { startActivity(Intent(this@MainActivity, AdminActivity::class.java)) }
        }
        @JavascriptInterface fun selectRouterModel() {
            runOnUiThread { showRouterModelPicker(firstRun = false) }
        }
        @JavascriptInterface fun showThemePicker(currentTheme: String) {
            runOnUiThread {
                // Read the current language at dialog-open time; do not rely on a cached
                // Activity language value after the user changes language in Tools.
                val language = getSharedPreferences("zte", MODE_PRIVATE)
                    .getString("ui_language", "vi") ?: "vi"
                fun localized(vi: String, en: String, zh: String): String = when (language) {
                    "en" -> en
                    "zh-CN" -> zh
                    else -> vi
                }
                val themes = arrayOf(
                    localized("Sáng", "Light", "浅色"),
                    localized("Tối", "Dark", "深色"),
                    localized("Đen AMOLED", "AMOLED black", "AMOLED 黑色")
                )
                val keys = arrayOf("light", "dark", "amoled")
                val selected = keys.indexOf(currentTheme).coerceAtLeast(0)
                AlertDialog.Builder(this@MainActivity)
                    .setTitle(localized("Giao diện", "Appearance", "外观"))
                    .setSingleChoiceItems(themes, selected) { dialog, which ->
                        val theme = keys.getOrNull(which) ?: "dark"
                        dashboard.evaluateJavascript("setTheme('$theme')", null)
                        dialog.dismiss()
                    }
                    .setNegativeButton(localized("Đóng", "Close", "关闭"), null)
                    .showZteStyled()
            }
        }
        @JavascriptInterface fun showMessage(message: String) {
            runOnUiThread { Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show() }
        }
        @JavascriptInterface fun refreshLocalNetwork() {
            val prefs = getSharedPreferences("zte", MODE_PRIVATE)
            if (!ZteSession.authenticated || ZteSession.client == null) {
                runOnUiThread { dashboard.evaluateJavascript("window.renderLocalNetwork && renderLocalNetwork(null)", null) }
                return
            }
            if (localNetworkBusy) return
            localNetworkBusy = true
            io.execute {
                val payload = try {
                    ZteSession.client?.readLocalNetworkStatus()
                        ?: JSONObject().put("error", "Chưa có phiên Router")
                } catch (e: Exception) {
                    JSONObject().put("error", e.message ?: "Không đọc được Local Network Status")
                } finally {
                    localNetworkBusy = false
                }
                runOnUiThread {
                    if (!isFinishing && ::dashboard.isInitialized) {
                        val encoded = JSONObject.quote(payload.toString())
                        dashboard.evaluateJavascript("window.renderLocalNetwork && renderLocalNetwork(JSON.parse($encoded))", null)
                    }
                }
            }
        }

        @JavascriptInterface fun refreshDnsConfiguration() {
            runDnsOperation("read", JSONObject())
        }
        @JavascriptInterface fun applyDnsConfiguration(action: String, payloadJson: String) {
            val payload = try { JSONObject(payloadJson) } catch (_: Exception) { JSONObject() }
            runDnsOperation(action, payload)
        }
        @JavascriptInterface fun refreshLanManagement() {
            runLanManagement("read", JSONObject())
        }
        @JavascriptInterface fun applyDhcpBinding(action: String, payloadJson: String) {
            val payload = try { JSONObject(payloadJson) } catch (_: Exception) { JSONObject() }
            runLanManagement(action, payload)
        }
        private fun runLanManagement(action: String, payload: JSONObject) {
            val routerModel = getSharedPreferences("zte", MODE_PRIVATE).getString("router_model", RouterDefaults.HV3601P) ?: RouterDefaults.HV3601P
            if (!ZteSession.authenticated || ZteSession.client == null) {
                runOnUiThread { dashboard.evaluateJavascript("window.renderLanManagement && renderLanManagement({error:'Hãy đăng nhập F6601P trước.'})", null) }
                return
            }
            if (lanManagementBusy) return
            lanManagementBusy = true
            localNetworkIo.execute {
                val result = try {
                    val client = ZteSession.client ?: throw IllegalStateException("Chưa có phiên Router")
                    if (action == "read") {
                        if (routerModel == RouterDefaults.F6601P) client.readF6601pLanManagement()
                        else client.readHv3601pLanManagement()
                    } else {
                        if (routerModel == RouterDefaults.F6601P) client.applyF6601pDhcpBinding(action, payload)
                        else throw IllegalArgumentException("HV3601P chỉ hỗ trợ xem LAN; không có thao tác ghi được tích hợp.")
                    }
                } catch (e: Exception) {
                    JSONObject().put("error", e.message ?: "Không thao tác được LAN Management")
                } finally {
                    lanManagementBusy = false
                }
                runOnUiThread {
                    if (!isFinishing && ::dashboard.isInitialized) {
                        val encoded = JSONObject.quote(result.toString())
                        dashboard.evaluateJavascript("window.renderLanManagement && renderLanManagement(JSON.parse($encoded))", null)
                    }
                }
            }
        }
        private fun runDnsOperation(action: String, payload: JSONObject) {
            val prefs = getSharedPreferences("zte", MODE_PRIVATE)
            if (prefs.getString("router_model", RouterDefaults.HV3601P) != RouterDefaults.F6601P) {
                runOnUiThread { dashboard.evaluateJavascript("window.renderDnsConfiguration && renderDnsConfiguration({error:'DNS Configuration chỉ hỗ trợ F6601P.'})", null) }
                return
            }
            if (!ZteSession.authenticated || ZteSession.client == null) {
                runOnUiThread { dashboard.evaluateJavascript("window.renderDnsConfiguration && renderDnsConfiguration({error:'Hãy đăng nhập F6601P trước.'})", null) }
                return
            }
            if (dnsBusy) return
            dnsBusy = true
            localNetworkIo.execute {
                val result = try {
                    val client = ZteSession.client ?: throw IllegalStateException("Chưa có phiên Router")
                    if (action == "read") client.readF6601pDnsConfiguration()
                    else client.applyF6601pDnsAction(action, payload)
                } catch (e: Exception) {
                    JSONObject().put("error", e.message ?: "Không thao tác được DNS")
                } finally {
                    dnsBusy = false
                }
                runOnUiThread {
                    if (!isFinishing && ::dashboard.isInitialized) {
                        val encoded = JSONObject.quote(result.toString())
                        dashboard.evaluateJavascript("window.renderDnsConfiguration && renderDnsConfiguration(JSON.parse($encoded))", null)
                    }
                }
            }
        }
        @JavascriptInterface fun getSnapshot(): String =
            getSharedPreferences("zte", MODE_PRIVATE).getString("snapshot", "") ?: ""
        @JavascriptInterface fun getSnapshotTime(): String =
            getSharedPreferences("zte", MODE_PRIVATE).getString("snapshot_time", "Chưa có dữ liệu") ?: "Chưa có dữ liệu"
        @JavascriptInterface fun getSnapshotJson(): String =
            getSharedPreferences("zte", MODE_PRIVATE).getString("snapshot_json", "") ?: ""
        @JavascriptInterface fun getRouterInfoJson(): String =
            getSharedPreferences("zte", MODE_PRIVATE).getString("router_info_json", "") ?: ""
        @JavascriptInterface fun getAutoStatus(): String =
            getSharedPreferences("zte", MODE_PRIVATE).getString("auto_status", "Chưa đăng nhập Router") ?: "Chưa đăng nhập Router"
        @JavascriptInterface fun getAutoUrl(): String = ZteSession.routerUrl
        @JavascriptInterface fun isF6601p(): Boolean =
            getSharedPreferences("zte", MODE_PRIVATE).getString("router_model", RouterDefaults.HV3601P) == RouterDefaults.F6601P
        @JavascriptInterface fun getRouterDisplayName(): String {
            val key = getSharedPreferences("zte", MODE_PRIVATE).getString("router_model", RouterDefaults.HV3601P)
            return RouterDefaults.displayName(key)
        }
        @JavascriptInterface fun setUiLanguage(language: String) {
            val safe = if (language in setOf("vi", "en", "zh-CN")) language else "vi"
            getSharedPreferences("zte", MODE_PRIVATE).edit().putString("ui_language", safe).apply()
        }
        @JavascriptInterface fun isInitialSetupRequired(): Boolean =
            getSharedPreferences("zte", MODE_PRIVATE).getString("router_model", null).isNullOrBlank()

        @JavascriptInterface fun completeInitialSetup(language: String, modelKey: String): Boolean {
            val safeLanguage = if (language in setOf("vi", "en", "zh-CN")) language else "vi"
            val safeModel = if (modelKey == "F6601P_VT9310P2N7") "F6601P_VT9310P2N7" else RouterDefaults.HV3601P
            val prefs = getSharedPreferences("zte", MODE_PRIVATE)
            prefs.edit()
                .putString("ui_language", safeLanguage)
                .putString("router_model", safeModel)
                .putString("router", RouterDefaults.urlFor(safeModel))
                .apply()
            ZteSession.routerUrl = RouterDefaults.urlFor(safeModel)
            runOnUiThread { startForSelectedRouter() }
            return true
        }
        @JavascriptInterface fun isSnapshotStale(): Boolean =
            getSharedPreferences("zte", MODE_PRIVATE).getBoolean("snapshot_stale", false)
        @JavascriptInterface fun isLoggedIn(): Boolean = ZteSession.authenticated
        @JavascriptInterface fun getRefreshIntervalSeconds(): Int =
            getSharedPreferences("zte", MODE_PRIVATE).getInt("refresh_interval_seconds", 240).coerceIn(10, 3600)
        @JavascriptInterface fun setRefreshIntervalSeconds(seconds: Int): Boolean {
            if (seconds !in 10..3600) return false
            getSharedPreferences("zte", MODE_PRIVATE).edit().putInt("refresh_interval_seconds", seconds).apply()
            runOnUiThread {
                handler.removeCallbacks(refreshTask)
                handler.postDelayed(refreshTask, refreshIntervalMs())
            }
            return true
        }
        @JavascriptInterface fun rebootRouter() {
            runOnUiThread {
                if (!ZteSession.authenticated || ZteSession.client == null) {
                    Toast.makeText(this@MainActivity, "Hãy đăng nhập Router trước khi reboot", Toast.LENGTH_LONG).show()
                    return@runOnUiThread
                }
                if (rebootInProgress) return@runOnUiThread
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Xác nhận Reboot Router")
                    .setMessage("Bạn có chắc chắn muốn khởi động lại Router này?\n\nWi-Fi và Internet sẽ tạm ngắt. Router thường cần khoảng 5 phút để khởi động lại. Không chọn nếu bạn đang truy cập từ xa và không thể kết nối lại.")
                    .setNegativeButton("Hủy", null)
                    .setPositiveButton("Reboot") { _, _ ->
                        if (rebootInProgress) return@setPositiveButton
                        val client = ZteSession.client
                        if (client == null || !ZteSession.authenticated) {
                            Toast.makeText(this@MainActivity, "Phiên Router không còn hợp lệ", Toast.LENGTH_LONG).show()
                            return@setPositiveButton
                        }
                        rebootInProgress = true
                        Toast.makeText(this@MainActivity, "Đang gửi lệnh Reboot…", Toast.LENGTH_SHORT).show()
                        io.execute {
                            try {
                                client.rebootRouter()
                                ZteSession.authenticated = false
                                ZteSession.client = null
                                rebootRecoveryActive = true
                                rebootRecoveryStartedAt = System.currentTimeMillis()
                                getSharedPreferences("zte", MODE_PRIVATE).edit()
                                    .putBoolean("snapshot_stale", true)
                                    .putString("auto_status", "Router đang khởi động lại · tạm dừng đồng bộ…")
                                    .apply()
                                runOnUiThread {
                                    handler.removeCallbacks(refreshTask)
                                    refreshSnapshotUi()
                                    Toast.makeText(this@MainActivity, "Router đã nhận lệnh Reboot. App sẽ tự kết nối lại khi Router hoạt động.", Toast.LENGTH_LONG).show()
                                    handler.postDelayed(rebootRecoveryPoll, 10_000L)
                                }
                            } catch (e: Exception) {
                                runOnUiThread {
                                    Toast.makeText(this@MainActivity, e.message ?: "Không thể Reboot Router", Toast.LENGTH_LONG).show()
                                }
                            } finally {
                                if (!rebootRecoveryActive) rebootInProgress = false
                            }
                        }
                    }
                    .showZteStyled()
            }
        }
        @JavascriptInterface fun refreshNow() { runOnUiThread { refreshFromRouter() } }
        @JavascriptInterface fun logout() {
            io.execute {
                try { ZteSession.client?.logout() } catch (_: Exception) {}
                ZteSession.authenticated = false
                ZteSession.client = null
                CredentialVault.clear(this@MainActivity)
                clearSnapshot("Đã đăng xuất Router")
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "Đã đăng xuất Router", Toast.LENGTH_SHORT).show()
                    if (::dashboard.isInitialized) dashboard.evaluateJavascript("window.renderLocalNetwork && renderLocalNetwork(null)", null)
                    refreshSnapshotUi()
                }
            }
        }
    }

    private fun refreshSnapshotUi() {
        if (::dashboard.isInitialized) dashboard.evaluateJavascript("window.updateRouterIdentity && updateRouterIdentity(); window.refreshSnapshot && refreshSnapshot();", null)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (::dashboard.isInitialized) {
            dashboard.evaluateJavascript("handleAndroidBack()") { result ->
                if (result != "true") super@MainActivity.onBackPressed()
            }
        } else super.onBackPressed()
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != donateSaveRequestCode) return
        val asset = pendingDonateAsset
        pendingDonateAsset = null
        val uri = data?.data
        if (resultCode != RESULT_OK || uri == null || asset == null) return
        try {
            contentResolver.openOutputStream(uri)?.use { output -> assets.open(asset).use { input -> input.copyTo(output) } }
            val message = if (asset.contains("momo")) "MoMo QR image saved." else "Vietcombank QR image saved."
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, e.message ?: "Could not save QR image", Toast.LENGTH_LONG).show()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        io.shutdownNow()
        localNetworkIo.shutdownNow()
        dashboard.stopLoading()
        dashboard.destroy()
        super.onDestroy()
    }
}
