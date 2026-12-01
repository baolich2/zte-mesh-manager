package com.ztemeshmanager.app

import android.util.Log
import android.util.Xml
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.HttpCookie
import java.net.HttpURLConnection
import java.net.URL
import org.xmlpull.v1.XmlPullParser
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.KeyFactory
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import android.util.Base64
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager


data class PreemptCandidate(val sessionId: String, val description: String)

/** Native HTTP client for the locally administered ZTE router. */
class ZteApiClient(private val baseUrl: String, private val modelKey: String = "HV3601P_V93_FPT") {
    private val cookies = CookieManager(null, CookiePolicy.ACCEPT_ALL)
    private var sessionToken: String = ""

    init { configureTlsForPrivateRouter() }

    @Suppress("DEPRECATION")
    private fun configureTlsForPrivateRouter() {
        // Many ISP routers use a self-signed certificate. Traffic remains HTTPS and is
        // restricted by the caller to the configured private router address.
        val trustAll = arrayOf<TrustManager>(object : X509TrustManager {
            override fun getAcceptedIssuers() = arrayOf<java.security.cert.X509Certificate>()
            override fun checkClientTrusted(chain: Array<java.security.cert.X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<java.security.cert.X509Certificate>?, authType: String?) {}
        })
        val context = SSLContext.getInstance("TLS")
        context.init(null, trustAll, SecureRandom())
        HttpsURLConnection.setDefaultSSLSocketFactory(context.socketFactory)
        HttpsURLConnection.setDefaultHostnameVerifier(HostnameVerifier { _, _ -> true })
    }

    fun login(username: String, password: String): JSONObject {
        if (modelKey == "F6601P_VT9310P2N7") return loginF6601p(username, password)
        // The router web UI sets this client-side cookie after checking that cookies
        // are supported. Native HTTP clients do not execute that JavaScript, so add
        // the same marker explicitly before opening the landing page. The SID_HTTPS_
        // session cookie is still issued and managed by the router as before.
        logDiag("LOGIN begin: baseHost=${safeHost(baseUrl)}, cookieStore=${cookieStoreSummary()}")
        ensureCookieSupportMarker()
        logDiag("LOGIN marker initialized: cookieStore=${cookieStoreSummary()}")
        // The browser first opens the router root page. This initializes the HTTPS
        // session cookie (SID_HTTPS_) before the loginData AJAX endpoints are called.
        // Without this bootstrap, some ZTE firmware responds with an XML challenge/error
        // where the client expects the login_entry JSON object.
        val landingPage = getText("/")
        logDiag("LOGIN stage=landingPage complete: responseLength=${landingPage.length}, cookieStore=${cookieStoreSummary()}")
        if (landingPage.isBlank()) throw IllegalStateException("Router không trả về trang khởi tạo phiên HTTPS")

        val initial = getJson("/?_type=loginData&_tag=login_entry", "khởi tạo login_entry")
        logDiag("LOGIN stage=login_entry complete: hasSessToken=${initial.optString("sess_token").isNotBlank()}, cookieStore=${cookieStoreSummary()}")
        val initialToken = initial.optString("sess_token")
        if (initialToken.isBlank()) throw IllegalStateException("Router không cấp sess_token ở bước khởi tạo")
        val tokenResponse = getText("/?_type=loginData&_tag=login_token&_=${System.currentTimeMillis()}")
        logDiag("LOGIN stage=login_token complete: responseLength=${tokenResponse.length}, cookieStore=${cookieStoreSummary()}")
        val tokenValue = extractXmlValue(tokenResponse)
        if (tokenValue.isBlank()) throw IllegalStateException("Không lấy được login_token dạng XML từ Router")

        // Match the reference ZTE client flow: SHA-256(password + login_token).
        // login_token is the numeric challenge returned as XML by login_token endpoint.
        val passwordHash = sha256(password + tokenValue)
        val body = linkedMapOf(
            "Password" to passwordHash,
            "Username" to username,
            "_sessionTOKEN" to initialToken,
            "action" to "login"
        )
        val result = postJson("/?_type=loginData&_tag=login_entry", body)
        val loginError = result.optString("loginErrMsg")
        logDiag("LOGIN stage=login_submit complete: hasSessToken=${result.optString("sess_token").isNotBlank()}, loginNeedRefresh=${result.optBoolean("login_need_refresh", false)}, hasLoginErrMsg=${loginError.isNotBlank()}, cookieStore=${cookieStoreSummary()}")
        if (isKnownCredentialRejection(loginError, "HV3601P_V93_FPT")) {
            logDiag("LOGIN rejected: Router returned the captured HV3601P credential-error message")
            throw IllegalStateException("AUTH_REJECTED: Router rejected the username or password")
        }
        // Preserve the v0.5.3/v0.4.5 native login behavior: use the token returned
        // by login_entry. Only reload the root document when the router explicitly asks
        // for it; do not overwrite a valid login token with a token scraped from an
        // unrelated/stale root-page response.
        sessionToken = result.optString("sess_token", initialToken).ifBlank { initialToken }
        if (result.optBoolean("login_need_refresh", false)) getText("/")
        val topology = getJson("/?_type=menuData&_tag=topo_lua.lua&_=${System.currentTimeMillis()}")
        logDiag("LOGIN stage=topology complete: hasController=${topology.has("controllerData")}, hasAgentLayer1=${topology.has("agentlay1")}, cookieStore=${cookieStoreSummary()}")
        if (!topology.has("controllerData") && !topology.has("agentlay1")) {
            val err = result.optString("loginErrMsg").ifBlank { "Router chưa xác nhận đăng nhập qua API Topology" }
            throw IllegalStateException(err)
        }
        return result
    }

    /**
     * Recognize only credential-rejection messages evidenced by the captured
     * HV3601P/F6601P login_entry responses. An arbitrary non-empty loginErrMsg
     * is not enough to clear saved credentials or report a wrong password.
     */
    private fun isKnownCredentialRejection(rawMessage: String, model: String): Boolean {
        if (rawMessage.isBlank()) return false
        val message = rawMessage
            .replace(Regex("(?is)<[^>]+>"), " ")
            .replace("&nbsp;", " ", ignoreCase = true)
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase(java.util.Locale.ROOT)
        return when (model) {
            "HV3601P_V93_FPT" -> message.contains("username or password is error")
            "F6601P_VT9310P2N7" ->
                (message.contains("không đúng thông tin") &&
                    (message.contains("mật khẩu") || message.contains("tài khoản"))) ||
                    message.contains("password")
            else -> false
        }
    }

    /** F6601P VT9.3.10P2N7 uses a different login sequence and topology payload. */
    /** F6601P F6600P-compatible challenge login, following the working Go tracker client. */
    private fun loginF6601p(username: String, password: String): JSONObject {
        logDiag("F6601P LOGIN begin: host=${safeHost(baseUrl)}")
        ensureCookieSupportMarker()

        // Reference flow in zte-tracker-bot 1.0.3:
        // 1) GET login_entry to obtain the initial sess_token.
        // 2) GET login_token to obtain the challenge.
        // 3) POST login_entry with SHA256(password + challenge) and initial sess_token.
        // 4) If login_need_refresh=true, GET "/" before opening the topology view.
        val initial = getJson("/?_type=loginData&_tag=login_entry", "F6601P initial login_entry")
        val initialToken = initial.optString("sess_token")
        if (initialToken.isBlank()) {
            throw IllegalStateException("F6601P không cấp sess_token khởi tạo")
        }
        logDiag("F6601P LOGIN stage=initial-session complete: tokenPresent=true cookieStore=${cookieStoreSummary()}")

        val tokenXml = getText("/?_type=loginData&_tag=login_token&_=${System.currentTimeMillis()}")
        val challenge = extractXmlValue(tokenXml)
        if (challenge.isBlank()) throw IllegalStateException("F6601P không cấp login_token")
        logDiag("F6601P LOGIN stage=challenge complete: challengePresent=true")

        val hash = sha256(password + challenge)
        val result = postJson("/?_type=loginData&_tag=login_entry", linkedMapOf(
            "action" to "login",
            "Username" to username,
            "Password" to hash,
            "_sessionTOKEN" to initialToken
        ))
        val err = result.optString("loginErrMsg")
        val lock = result.optInt("lockingTime", 0)
        if (lock > 0) throw IllegalStateException("F6601P khóa đăng nhập $lock giây")
        if (isKnownCredentialRejection(err, "F6601P_VT9310P2N7")) {
            logDiag("F6601P LOGIN rejected: Router returned the captured credential-error message")
            throw IllegalStateException("AUTH_REJECTED: Router rejected the username or password")
        }

        sessionToken = result.optString("sess_token").ifBlank { initialToken }
        if (sessionToken.isBlank()) throw IllegalStateException("F6601P không trả về sess_token sau đăng nhập")
        logDiag("F6601P LOGIN stage=login-submit complete: tokenPresent=true refresh=${result.optBoolean("login_need_refresh", false)} cookieStore=${cookieStoreSummary()}")

        // The Go reference client uses the router-requested root refresh here.
        // Do not send wizardData/closeaction: it is a browser Easy Setup navigation
        // action, not part of the working F6600P-compatible API login flow.
        if (result.optBoolean("login_need_refresh", false)) {
            val refreshed = getText("/")
            if (refreshed.isBlank()) throw IllegalStateException("F6601P không tải được trang sau login refresh")
        }

        // Match GetTopologyRaw() in the Go reference: enter the Topology view first,
        // then request topo_lua.lua. The page request initializes the menu/session context.
        val topologyPage = getText("/?_type=menuView&_tag=mmTopology&Menu3Location=0&_=${System.currentTimeMillis()}")
        if (topologyPage.isBlank()) throw IllegalStateException("F6601P không tải được trang Topology")
        val topology = getJson("/?_type=menuData&_tag=topo_lua.lua&_=${System.currentTimeMillis()}", "F6601P topology")
        if (!topology.has("controllerData")) {
            throw IllegalStateException("F6601P đăng nhập chưa xác thực được controllerData")
        }

        // This endpoint is a topology status probe, not a prerequisite for authentication.
        try {
            getText("/?_type=menuData&_tag=topo_save_lua.lua&_=${System.currentTimeMillis()}")
        } catch (e: Exception) {
            logDiag("F6601P topo_save status unavailable: ${e.javaClass.simpleName}")
        }
        logDiag("F6601P LOGIN success: controllerDataPresent=true cookieStore=${cookieStoreSummary()}")
        return result
    }

    private fun readF6601pMesh(): JSONObject {
        val topology = getJson("/?_type=menuData&_tag=topo_lua.lua&_=${System.currentTimeMillis()}", "F6601P topology")
        val controller = topology.optJSONObject("controllerData")
            ?: throw IllegalStateException("F6601P không có controllerData trong Topology")
        val aps = JSONArray()
        val clients = JSONArray()
        val perNode = JSONArray()
        val controllerAp = normalizeAp(controller, true)
        controllerAp.put("parent", "")
        aps.put(controllerAp)

        // F6601P topology uses object maps agentlay1..agentlay8, not JSON arrays.
        for (layer in 1..8) {
            val layerObj = topology.optJSONObject("agentlay$layer") ?: continue
            val count = layerObj.optInt("MGET_INST_NUM", 0)
            for (index in 0 until count) {
                val node = layerObj.optJSONObject(index.toString()) ?: continue
                val parentInst = node.optString("instID_Parent").ifBlank { "MESH.CONTROLLER" }
                val ap = normalizeAp(node, false).put("parent", parentInst)
                aps.put(ap)
            }
        }

        // GetALLAP is the firmware's dedicated AP inventory. Merge only fields that
        // exist; preserve topology's explicit instID_Parent relationship.
        try {
            val all = getJson("/?_type=menuData&_tag=topo_lua.lua&Action=GetALLAP&_=${System.currentTimeMillis()}", "F6601P GetALLAP")
                .optJSONObject("apData")
            if (all != null) {
                val keys = all.keys().asSequence().filter { it != "MGET_INST_NUM" }.toList().sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }
                for (key in keys) {
                    val item = all.optJSONObject(key) ?: continue
                    val mac = normalizeMac(item.optString("MacAddr"))
                    val target = (0 until aps.length()).mapNotNull { aps.optJSONObject(it) }
                        .firstOrNull { normalizeMac(it.optString("mac")) == mac }
                    if (target != null) mergeApFields(target, item)
                    else if (mac.isNotBlank()) aps.put(normalizeAp(item, item.optString("role") == "controller"))
                }
            }
        } catch (e: Exception) { logDiag("F6601P GetALLAP unavailable: ${e.javaClass.simpleName}") }

        // GetALLClients currently reports MGET_INST_NUM=0 on the supplied capture.
        // Still query it and accept rows if the firmware returns them; per-AP popup
        // remains the source for associated clients when that inventory is empty.
        val globalClients = try {
            getJson("/?_type=menuData&_tag=topo_lua.lua&Action=GetALLClients&_=${System.currentTimeMillis()}", "F6601P GetALLClients")
        } catch (e: Exception) { JSONObject() }
        val globalRows = mutableListOf<JSONObject>()
        collectClientObjects(globalClients, globalRows)

        for (i in 0 until aps.length()) {
            val ap = aps.optJSONObject(i) ?: continue
            val mac = ap.optString("mac")
            val detail = try {
                getJson("/?_type=menuData&_tag=topo_lua.lua&ParentID=${URLEncoder.encode(mac, "UTF-8")}&Action=GetPopData&_=${System.currentTimeMillis()}", "F6601P GetPopData")
            } catch (e: Exception) { JSONObject().put("readError", e.message ?: "Không đọc được chi tiết AP") }
            appendNodeDetail(detail, ap, clients, perNode)
        }

        // Add global inventory rows only when they contain a MAC not already seen.
        val seen = HashSet<String>()
        for (i in 0 until clients.length()) seen.add(normalizeMac(clients.optJSONObject(i)?.optString("mac").orEmpty()))
        for (raw in globalRows) {
            val mac = normalizeMac(raw.optString("MacAddr", raw.optString("MACAddress")))
            if (mac.isBlank() || !seen.add(mac)) continue
            clients.put(JSONObject().put("name", raw.optString("HostName", raw.optString("DeviceName", "Thiết bị không tên")))
                .put("ip", raw.optString("IpAddr", raw.optString("IPAddress"))).put("mac", raw.optString("MacAddr", raw.optString("MACAddress")))
                .put("kind", "Wi-Fi/LAN").put("band", raw.optString("AccessType")).put("upstream", "Chưa xác định AP"))
        }
        val controllerMac = controller.optString("MacAddr")
        return JSONObject().put("url", baseUrl).put("capturedAt", System.currentTimeMillis())
            .put("controllerMac", controllerMac).put("aps", aps).put("clients", clients).put("perNode", perNode)
            .put("inventory", JSONObject().put("wlan", clients.length()).put("lan", 0))
            .put("topology", topology).put("allClientsRaw", globalClients).put("model", "F6601P_VT9310P2N7")
    }

    private fun mergeApFields(target: JSONObject, source: JSONObject) {
        val mapping = mapOf("IpAddr" to "ip", "DeviceName" to "name", "AccessType" to "backhaul", "LinkSpeed" to "linkSpeed",
            "BhStaRssi" to "rssi", "BhStaSnr" to "snr", "SoftwareVer" to "software", "accdevCount" to "clientsCount")
        mapping.forEach { (from, to) -> if (source.has(from)) target.put(to, source.optString(from)) }
    }

    private fun collectClientObjects(value: Any?, out: MutableList<JSONObject>, depth: Int = 0) {
        if (depth > 6 || value == null || value == JSONObject.NULL) return
        when (value) {
            is JSONArray -> for (i in 0 until value.length()) collectClientObjects(value.opt(i), out, depth + 1)
            is JSONObject -> {
                if (value.has("MacAddr") || value.has("MACAddress")) out.add(value)
                else { val keys = value.keys(); while (keys.hasNext()) collectClientObjects(value.opt(keys.next()), out, depth + 1) }
            }
        }
    }

    private fun ensureCookieSupportMarker() {
        val uri = URL(baseUrl.trimEnd('/') + "/").toURI()
        val marker = HttpCookie("_TESTCOOKIESUPPORT_HTTPS_", "1").apply {
            // The router browser sends this as a legacy Netscape cookie pair:
            // _TESTCOOKIESUPPORT_HTTPS_=1. HttpCookie defaults to Version 1,
            // which adds $Version/$Path attributes and does not match Chrome.
            // Force Version 0 so CookieManager emits the exact name=value form.
            version = 0
            path = "/"
            setSecure(uri.scheme.equals("https", ignoreCase = true))
        }
        cookies.cookieStore.cookies
            .filter { it.name == marker.name }
            .forEach { cookies.cookieStore.remove(uri, it) }
        cookies.cookieStore.add(uri, marker)
    }

    /**
     * Requests the Router to preempt an already active administrator session.
     * The preempt_sessid must be obtained dynamically from the Router's conflict
     * flow; never persist or hard-code a captured session ID.
     */
    /** Read the router conflict page and extract the currently offered admin sessions. */
    fun getPreemptCandidates(): List<PreemptCandidate> {
        val html = getText("/")
        if (html.isBlank()) return emptyList()
        val inputRegex = Regex("(?is)<input\\b([^>]*\\bname\\s*=\\s*['\"]preempt_sessid['\"][^>]*)>")
        val result = mutableListOf<PreemptCandidate>()
        for (match in inputRegex.findAll(html)) {
            val attrs = match.groupValues[1]
            val id = Regex("(?is)\\bvalue\\s*=\\s*(['\"])(.*?)\\1").find(attrs)?.groupValues?.get(2)
                ?: Regex("(?is)\\bvalue\\s*=\\s*([^\\s>]+)").find(attrs)?.groupValues?.get(1)
                ?: continue
            if (id.isBlank()) continue
            val radioId = Regex("(?is)\\bid\\s*=\\s*(['\"])(.*?)\\1").find(attrs)?.groupValues?.get(2).orEmpty()
            val label = if (radioId.isNotBlank()) {
                Regex("(?is)<label\\b[^>]*\\bfor\\s*=\\s*['\"]" + Regex.escape(radioId) + "['\"][^>]*>(.*?)</label>")
                    .find(html)?.groupValues?.get(1).orEmpty()
            } else ""
            val nearby = if (label.isNotBlank()) label else html.substring(match.range.last + 1, (match.range.last + 300).coerceAtMost(html.length))
                .replace(Regex("(?is)<[^>]+>"), " ")
            val description = decodeHtml(nearby).replace(Regex("\\s+"), " ").trim().take(160)
                .ifBlank { "Phiên quản trị đang hoạt động" }
            if (result.none { it.sessionId == id }) result += PreemptCandidate(id, description)
        }
        return result
    }

    private fun decodeHtml(value: String): String = value
        .replace("&nbsp;", " ", true).replace("&amp;", "&", true)
        .replace("&lt;", "<", true).replace("&gt;", ">", true)
        .replace("&quot;", "\"", true).replace("&#39;", "'", true)

    fun preemptLoginSession(preemptSessionId: String): JSONObject {
        val id = preemptSessionId.trim()
        require(id.isNotBlank()) { "Router không cung cấp preempt_sessid hợp lệ" }
        val result = postJson("/?_type=loginData&_tag=login_preempt", linkedMapOf(
            "_type" to "loginData",
            "_tag" to "login_preempt",
            "preempt_sessid" to id,
            "action" to "preempt"
        ))
        if (!result.optBoolean("login_need_refresh", false)) {
            throw IllegalStateException("Router chưa xác nhận login_preempt: ${result}")
        }
        return result
    }

    /**
     * Finish the captured HV3601P V9.3 FPT preempt flow on the same HTTP client.
     * login_preempt returns login_need_refresh=true and rotates SID_HTTPS_ cookies;
     * the Web UI then refreshes the root page and opens Topology without another
     * login_entry submission. Verify a usable Mesh snapshot before reporting success.
     */
    fun finishHv3601pPreemptLogin(): JSONObject {
        require(modelKey == RouterDefaults.HV3601P) { "Luồng preempt refresh này chỉ dành cho HV3601P" }
        val refreshed = getText("/")
        if (refreshed.isBlank()) throw IllegalStateException("HV3601P không tải được trang sau login_preempt refresh")
        val mesh = readMesh()
        if ((mesh.optJSONArray("aps")?.length() ?: 0) == 0) {
            throw IllegalStateException("HV3601P chưa xác nhận đăng nhập qua dữ liệu Topology sau login_preempt")
        }
        logDiag("HV3601P LOGIN preempt complete: topologyVerified=true cookieStore=${cookieStoreSummary()}")
        return mesh
    }

    fun logout() {
        val token = sessionToken
        if (token.isNotBlank()) {
            postJson("/?_type=loginData&_tag=logout_entry", linkedMapOf("IF_LogOff" to "1", "_sessionTOKEN" to token))
        }
        cookies.cookieStore.removeAll()
        sessionToken = ""
    }


    /**
     * Read model-specific Router Information using the exact endpoints captured
     * from each firmware. This is deliberately separate from readMesh(): a
     * missing information endpoint must never make Topology/Clients fail.
     */
    /** Reboot the currently authenticated controller using the firmware's native reboot flow. */
    fun rebootRouter(): JSONObject {
        val modelLabel = if (modelKey == "F6601P_VT9310P2N7" || modelKey == "F6601P_VT9.3.10P2N7") "F6601P" else "HV3601P"
        try {
            if (cookieValue("SID_HTTPS_").isBlank()) {
                throw IllegalStateException("Phiên Router chưa sẵn sàng; hãy đăng nhập lại")
            }

            // Both supported firmware families use the same reboot data endpoint.
            // The one-time _sessionTOKEN is generated by the reboot page and must
            // be read dynamically; never reuse tokens from browser captures.
            val page = getText("/?_type=menuView&_tag=rebootAndReset&Menu3Location=0&_=${System.currentTimeMillis()}")
            if (page.isBlank()) throw IllegalStateException("Router không trả về trang Reboot Management")
            val tokenRegex = Regex("""_sessionTmpToken\s*=\s*"((?:\\.|[^"\\])*)"""")
            val encodedToken = tokenRegex.findAll(page).lastOrNull()?.groupValues?.getOrNull(1).orEmpty()
            val token = decodeJavascriptString(encodedToken)
            if (token.isBlank()) throw IllegalStateException("Không lấy được token xác nhận reboot từ Router")

            // ZTE validates sensitive menuData actions with a Check header:
            // Base64(RSA-PKCS1v1.5(SHA256(exact form body))). Without this
            // signature, supported firmware responds with HTTP 400 even when
            // the session and one-time page token are valid.
            val body = linkedMapOf(
                "IF_ACTION" to "Restart",
                "Btn_restart" to "",
                "_sessionTOKEN" to token
            )
            val encodedBody = body.entries.joinToString("&") { (key, value) ->
                URLEncoder.encode(key, "UTF-8") + "=" + URLEncoder.encode(value, "UTF-8")
            }
            val checkHeader = createZteCheckHeader(encodedBody)
            val response = request(
                "POST",
                "/?_type=menuData&_tag=devmgr_restartmgr_lua.lua&_=${System.currentTimeMillis()}",
                encodedBody,
                mapOf("Accept" to "application/xml, text/xml, */*; q=0.01", "Check" to checkHeader)
            )
            val success = Regex("""<IF_ERRORPARAM>\s*SUCC\s*</IF_ERRORPARAM>""", RegexOption.IGNORE_CASE).containsMatchIn(response) &&
                Regex("""<IF_ERRORTYPE>\s*SUCC\s*</IF_ERRORTYPE>""", RegexOption.IGNORE_CASE).containsMatchIn(response)
            if (!success) {
                val errorId = Regex("""<IF_ERRORID>\s*([^<]+)\s*</IF_ERRORID>""", RegexOption.IGNORE_CASE)
                    .find(response)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                throw IllegalStateException("Router chưa xác nhận lệnh reboot${if (errorId.isNotBlank()) " (Error $errorId)" else ""}")
            }
            logDiag("$modelLabel reboot command accepted by router")
            return JSONObject().put("success", true).put("message", "Router đã nhận lệnh khởi động lại")
        } catch (e: Exception) {
            val detail = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
            throw IllegalStateException("$modelLabel reboot: $detail")
        }
    }


    /** Build the firmware's mandatory Check header for signed ZTE menu actions. */
    private fun createZteCheckHeader(formBody: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(formBody.toByteArray(Charsets.UTF_8))
        val digestHex = digest.joinToString("") { "%02x".format(it) }
        val publicKeyPem = """-----BEGIN PUBLIC KEY-----
MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAodPTerkUVCYmv28SOfRV
7UKHVujx/HjCUTAWy9l0L5H0JV0LfDudTdMNPEKloZsNam3YrtEnq6jqMLJV4ASb
1d6axmIgJ636wyTUS99gj4BKs6bQSTUSE8h/QkUYv4gEIt3saMS0pZpd90y6+B/9
hZxZE/RKU8e+zgRqp1/762TB7vcjtjOwXRDEL0w71Jk9i8VUQ59MR1Uj5E8X3WIc
fYSK5RWBkMhfaTRM6ozS9Bqhi40xlSOb3GBxCmliCifOJNLoO9kFoWgAIw5hkSIb
GH+4Csop9Uy8VvmmB+B3ubFLN35qIa5OG5+SDXn4L7FeAA5lRiGxRi8tsWrtew8w
nwIDAQAB
-----END PUBLIC KEY-----"""
        val keyBytes = publicKeyPem.lineSequence()
            .filterNot { it.startsWith("-----") }
            .joinToString("")
        val publicKey = KeyFactory.getInstance("RSA").generatePublic(
            X509EncodedKeySpec(Base64.decode(keyBytes, Base64.DEFAULT))
        )
        val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
        cipher.init(Cipher.ENCRYPT_MODE, publicKey)
        val encrypted = cipher.doFinal(digestHex.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    private fun decodeJavascriptString(value: String): String {
        if (value.isBlank()) return ""
        val out = StringBuilder()
        var i = 0
        while (i < value.length) {
            if (value[i] == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    'x' -> if (i + 3 < value.length) {
                        val code = value.substring(i + 2, i + 4).toIntOrNull(16)
                        if (code != null) { out.append(code.toChar()); i += 4; continue }
                        else { out.append(value[i]); i++ }
                    } else { out.append(value[i]); i++ }
                    '\\', '"' -> { out.append(value[i + 1]); i += 2 }
                    'n' -> { out.append('\n'); i += 2 }
                    'r' -> { out.append('\r'); i += 2 }
                    else -> { out.append(value[i + 1]); i += 2 }
                }
            } else {
                out.append(value[i]); i++
            }
        }
        return out.toString()
    }

    fun readRouterInfo(): JSONObject {
        val modelLabel = if (modelKey == "F6601P_VT9.3.10P2N7" || modelKey == "F6601P_VT9310P2N7") "F6601P" else "HV3601P"
        return try {
            if (modelKey == "F6601P_VT9310P2N7") readF6601pRouterInfo() else readHv3601pRouterInfo()
        } catch (e: Exception) {
            // Keep the error diagnostic useful without exposing response bodies, cookies,
            // serials or other router-provided values.
            val detail = e.message?.takeIf { it.startsWith("API ") || it.startsWith("XML ") || it.startsWith("Dữ liệu ") }
                ?: e.javaClass.simpleName
            throw IllegalStateException("$modelLabel Router Information: $detail")
        }
    }

    // F6601P still requires the Status Manager page context before its
    // devmgr_statusmgr_lua.lua request. Keep this helper for that model;
    // HV3601P Work Mode now uses the dedicated mpworkmode APIs.
    private fun initializeStatusManagerPage(): String {
        val page = getText("/?_type=menuView&_tag=statusMgr&Menu3Location=0&_=${System.currentTimeMillis()}")
        if (page.isBlank()) throw IllegalStateException("Không khởi tạo được trang Status Manager")
        logDiag("RouterInfo stage=statusMgr-page complete: responseLength=${page.length}")
        return page
    }

    private fun readHv3601pRouterInfo(): JSONObject {
        // Preserve the original Status Manager page initialization before
        // requesting OBJ_DEVINFO_ID. The firmware binds this data endpoint
        // to the page context; opening mpworkmode first can return a short
        // response without OBJ_DEVINFO_ID.
        routerInfoStage("API menuView statusMgr") { initializeStatusManagerPage() }
        val deviceXml = routerInfoStage("API devmgr_statusmgr_lua.lua") {
            getXml("/?_type=menuData&_tag=devmgr_statusmgr_lua.lua&_=${System.currentTimeMillis()}")
        }
        val device = routerInfoStage("XML OBJ_DEVINFO_ID") {
            parseZteInstances(deviceXml, "OBJ_DEVINFO_ID").firstOrNull()
                ?: throw IllegalStateException("không tìm thấy OBJ_DEVINFO_ID; responseLength=${deviceXml.length}; hasObject=${deviceXml.contains("OBJ_DEVINFO_ID")}")
        }
        // Read System Information while Status Manager is still the active
        // page context. Opening mpworkmode first can switch the firmware's
        // current page context and yield an empty/partial SystemInfo response.
        val warnings = JSONArray()
        var cpu = emptyMap<String, String>()
        var memory = emptyMap<String, String>()
        var uptime = emptyMap<String, String>()
        try {
            val systemXml = routerInfoStage("API SystemInfo_lua.lua") {
                getXml("/?_type=menuData&_tag=SystemInfo_lua.lua&_=${System.currentTimeMillis()}")
            }
            cpu = routerInfoStage("XML OBJ_CPUINFO_ID") {
                parseZteInstances(systemXml, "OBJ_CPUINFO_ID").firstOrNull().orEmpty()
            }
            memory = routerInfoStage("XML OBJ_MEMINFO_ID") {
                parseZteInstances(systemXml, "OBJ_MEMINFO_ID").firstOrNull().orEmpty()
            }
            uptime = routerInfoStage("XML OBJ_UPTIME_ID") {
                parseZteInstances(systemXml, "OBJ_UPTIME_ID").firstOrNull().orEmpty()
            }
            if (cpu.isEmpty() && memory.isEmpty() && uptime.isEmpty()) {
                warnings.put("SystemInfo_lua.lua không chứa các object CPU/MEM/UPTIME đã biết")
            }
        } catch (e: Exception) {
            warnings.put("Không đọc được SystemInfo_lua.lua (${e.javaClass.simpleName})")
            logDiag("RouterInfo warning: model=HV3601P stage=SystemInfo_lua.lua exception=${e.javaClass.simpleName}")
        }

        // Only after Device Information and System Information are collected,
        // open the dedicated Work Mode page and read its XML data.
        val workModeCode = routerInfoStage("API multiap_work_mode_lua.lua") {
            readHv3601pWorkMode()
        }

        return JSONObject()
            .put("modelKey", "HV3601P_V93_FPT")
            .put("model", firstValue(device, "ModelName"))
            .put("serialNumber", firstValue(device, "SerialNumber"))
            .put("hardwareVersion", firstValue(device, "HardwareVer"))
            .put("softwareVersion", firstValue(device, "SoftwareVer"))
            .put("bootVersion", firstValue(device, "BootVer"))
            .put("manufacturer", firstValue(device, "ManuFacturer"))
            .put("workMode", displayHv3601pWorkMode(workModeCode))
            .put("workModeCode", workModeCode)
            .put("versionDate", firstValue(device, "VerDate"))
            .put("cpuUsage", firstValue(cpu, "CPUUsage"))
            .put("memoryUsage", firstValue(memory, "MemoryUsage"))
            .put("uptimeSeconds", firstValue(uptime, "UpTime"))
            .put("warnings", warnings)
            .put("source", "multiap_work_mode_lua.lua + devmgr_statusmgr_lua.lua + SystemInfo_lua.lua")
            .put("readAt", System.currentTimeMillis())
    }

    private fun readF6601pRouterInfo(): JSONObject {
        // F6601P supplies device, CPU, memory and power-on time in one XML response.
        routerInfoStage("API menuView statusMgr") { initializeStatusManagerPage() }
        val xml = routerInfoStage("API devmgr_statusmgr_lua.lua") {
            getXml("/?_type=menuData&_tag=devmgr_statusmgr_lua.lua&_=${System.currentTimeMillis()}")
        }
        val device = routerInfoStage("XML OBJ_DEVINFO_ID") {
            parseZteInstances(xml, "OBJ_DEVINFO_ID").firstOrNull()
                ?: throw IllegalStateException("không tìm thấy OBJ_DEVINFO_ID; responseLength=${xml.length}; hasObject=${xml.contains("OBJ_DEVINFO_ID")}")
        }
        val resources = routerInfoStage("XML OBJ_CPUMEMUSAGE_ID") {
            parseZteInstances(xml, "OBJ_CPUMEMUSAGE_ID").firstOrNull().orEmpty()
        }
        val power = routerInfoStage("XML OBJ_POWERONTIME_ID") {
            parseZteInstances(xml, "OBJ_POWERONTIME_ID").firstOrNull().orEmpty()
        }
        val cores = JSONArray()
        for (core in 1..4) {
            val value = resources["CpuUsage$core"].orEmpty()
            if (value.isNotBlank()) cores.put(JSONObject().put("core", core).put("usage", value))
        }
        val serial = firstValue(device, "SerialNumber")
        val oui = firstValue(device, "ManuFacturerOui")
        val warnings = JSONArray()
        if (resources.isEmpty()) warnings.put("Không tìm thấy OBJ_CPUMEMUSAGE_ID")
        if (power.isEmpty()) warnings.put("Không tìm thấy OBJ_POWERONTIME_ID")
        return JSONObject()
            .put("modelKey", "F6601P_VT9310P2N7")
            .put("model", firstValue(device, "ModelName"))
            .put("serialNumber", if (oui.isNotBlank() && serial.isNotBlank()) "$oui-$serial" else serial)
            .put("hardwareVersion", firstValue(device, "HardwareVer"))
            .put("softwareVersion", firstValue(device, "SoftwareVer"))
            .put("softwareVersionExtent", firstValue(device, "SoftwareVerExtent"))
            .put("bootVersion", firstValue(device, "BootVer"))
            .put("manufacturer", firstValue(device, "ManuFacturer"))
            .put("manufacturerOui", oui)
            .put("versionDate", firstValue(device, "VerDate"))
            .put("cpuCores", cores)
            .put("memoryUsage", firstValue(resources, "MemUsage"))
            .put("uptimeSeconds", firstValue(power, "PowerOnTime"))
            .put("warnings", warnings)
            .put("source", "devmgr_statusmgr_lua.lua")
            .put("readAt", System.currentTimeMillis())
    }

    private inline fun <T> routerInfoStage(stage: String, block: () -> T): T {
        return try { block() } catch (e: Exception) {
            val safeMessage = e.message?.take(120)?.replace(Regex("[\\r\\n\\t]"), " ").orEmpty()
            logDiag("RouterInfo failure: stage=$stage exception=${e.javaClass.simpleName} detail=$safeMessage")
            throw IllegalStateException("$stage (${e.javaClass.simpleName}${if (safeMessage.isNotBlank()) ": $safeMessage" else ""})")
        }
    }

    fun readMesh(): JSONObject {
        if (modelKey == "F6601P_VT9310P2N7") return readF6601pMesh()
        val topology = getJson("/?_type=menuData&_tag=topo_lua.lua&_=${System.currentTimeMillis()}")
        val aps = JSONArray()
        val clients = JSONArray()
        val perNode = JSONArray()
        val controller = topology.optJSONObject("controllerData")
        if (controller != null) {
            val c = normalizeAp(controller, true)
            aps.put(c)
            val detail = try { readNode(controller.optString("MacAddr")) } catch (e: Exception) { JSONObject().put("readError", e.message ?: "Không đọc được Controller") }
            appendNodeDetail(detail, c, clients, perNode)
        }
        for (key in listOf("agentlay1", "agentlay2", "agentlay3")) {
            val nodes = topology.optJSONArray(key) ?: continue
            for (i in 0 until nodes.length()) {
                val node = nodes.optJSONObject(i) ?: continue
                val ap = normalizeAp(node, false)
                aps.put(ap)
                val detail = try { readNode(node.optString("MacAddr")) } catch (e: Exception) { JSONObject().put("readError", e.message ?: "Không đọc được node") }
                appendNodeDetail(detail, ap, clients, perNode)
            }
        }
        // The reference Linux client supplements topology popup data with independent
        // WLAN/LAN inventories. Those endpoints return ZTE XML Instance/ParaName/ParaValue.
        val inventory = readLegacyInventory()
        val controllerMac = controller?.optString("MacAddr").orEmpty()
        val seen = HashSet<String>()
        for (i in 0 until clients.length()) seen.add(normalizeMac(clients.optJSONObject(i)?.optString("mac").orEmpty()))
        for (i in 0 until inventory.length()) {
            val device = inventory.optJSONObject(i) ?: continue
            val mac = normalizeMac(device.optString("mac"))
            if (mac.isBlank() || !seen.add(mac)) continue
            // Like the Linux reference implementation, use Controller as a clearly
            // marked fallback when the legacy inventory does not expose a parent node.
            device.put("upstream", controller?.optString("DeviceName").orEmpty().ifBlank { "Controller (chưa xác định Node)" })
            device.put("upstreamMac", controllerMac)
            device.put("association", "fallback-controller")
            clients.put(device)
        }
        return JSONObject().put("url", baseUrl).put("capturedAt", System.currentTimeMillis())
            .put("controllerMac", controllerMac).put("aps", aps).put("clients", clients).put("perNode", perNode)
            .put("inventory", JSONObject().put("wlan", inventoryCount(inventory, "Wi-Fi")).put("lan", inventoryCount(inventory, "LAN")))
            .put("topology", topology)
    }


    private fun normalizeAp(o: JSONObject, controller: Boolean): JSONObject {
        val access = o.optString("AccessType")
        return JSONObject()
            .put("name", o.optString("DeviceName", if (controller) "Controller" else "Access Point"))
            .put("ip", o.optString("IpAddr"))
            .put("mac", o.optString("MacAddr"))
            .put("role", if (controller) "Controller" else o.optString("instID", "Agent"))
            .put("backhaul", access)
            .put("linkSpeed", o.optString("LinkSpeed"))
            .put("rssi", o.optString("BhStaRssi"))
            .put("snr", o.optString("BhStaSnr"))
            .put("parent", o.optString("instID_Parent"))
            .put("clientsCount", o.optInt("accdevCount", 0))
            .put("channel24", o.optString("Channel0"))
            .put("channel5", o.optString("Channel1"))
            .put("software", o.optString("SoftwareVer"))
            .put("macKey", normalizeMac(o.optString("MacAddr")))
    }

    private fun readNode(mac: String): JSONObject {
        if (mac.isBlank()) return JSONObject()
        val encoded = URLEncoder.encode(mac, "UTF-8")
        return getJson("/?_type=menuData&_tag=topo_lua.lua&ParentID=$encoded&Action=GetPopData&_=${System.currentTimeMillis()}")
    }

    private fun appendNodeDetail(detail: JSONObject, ap: JSONObject, allClients: JSONArray, perNode: JSONArray) {
        val readError = detail.optString("readError")
        if (readError.isNotBlank()) {
            perNode.put(JSONObject().put("name", ap.optString("name")).put("ip", ap.optString("ip"))
                .put("mac", ap.optString("mac")).put("clients", JSONArray()).put("clientCount", 0).put("readError", readError))
            return
        }
        val master = detail.optJSONObject("master")
        if (master != null) {
            listOf("LinkSpeed", "BhStaRssi", "BhStaSnr", "AccessType", "SoftwareVer", "Channel0", "Channel1", "IpAddr", "MacAddr", "DeviceName").forEach { key ->
                if (master.has(key)) {
                    val mapped = when (key) {
                        "LinkSpeed" -> "linkSpeed"; "BhStaRssi" -> "rssi"; "BhStaSnr" -> "snr"; "AccessType" -> "backhaul"
                        "SoftwareVer" -> "software"; "Channel0" -> "channel24"; "Channel1" -> "channel5"; "IpAddr" -> "ip"; "MacAddr" -> "mac"; else -> "name"
                    }
                    ap.put(mapped, master.optString(key))
                }
            }
        }
        val nodeClients = JSONArray()
        val groups = listOf(Triple("wlan2G", "2.4GHz", "Wi-Fi"), Triple("wlan5G", "5GHz", "Wi-Fi"), Triple("lan", "LAN", "LAN"))
        for ((key, band, kind) in groups) {
            val rows = extractClientRows(detail.opt(key))
            for (raw in rows) {
                val client = JSONObject()
                    .put("name", raw.optString("HostName").ifBlank { "Thiết bị không tên" })
                    .put("ip", raw.optString("IpAddr"))
                    .put("mac", raw.optString("MacAddr"))
                    .put("rssi", if (kind == "LAN") "" else raw.optString("Rssi"))
                    .put("snr", raw.optString("SNR"))
                    .put("band", band)
                    .put("kind", kind)
                    .put("mode", raw.optString("WirelessMode"))
                    .put("channel", raw.optString("Channel"))
                    .put("txRate", raw.optString("TxRateBps"))
                    .put("rxRate", raw.optString("RxRateBps"))
                    .put("time", raw.optString("AssocTime"))
                    .put("down", raw.optString("RxRateBps"))
                    .put("up", raw.optString("TxRateBps"))
                    .put("upstream", ap.optString("name"))
                nodeClients.put(client); allClients.put(client)
            }
        }
        val reportedCount = ap.optInt("clientsCount", 0)
        perNode.put(JSONObject().put("name", ap.optString("name")).put("ip", ap.optString("ip"))
            .put("mac", ap.optString("mac")).put("master", master ?: JSONObject()).put("clients", nodeClients)
            .put("clientCount", maxOf(nodeClients.length(), reportedCount))
            .put("reportedClientCount", reportedCount).put("countSource", if (nodeClients.length() > 0) "popup" else "topology-accdevCount")
            .put("raw", detail).put("readError", ""))
    }

    private fun extractClientRows(value: Any?): List<JSONObject> {
        val found = mutableListOf<JSONObject>()
        fun walk(item: Any?, depth: Int) {
            if (depth > 5 || item == null || item == JSONObject.NULL) return
            when (item) {
                is JSONArray -> for (i in 0 until item.length()) walk(item.opt(i), depth + 1)
                is JSONObject -> {
                    val looksLikeClient = item.has("MacAddr") || item.has("MACAddress") || item.has("IpAddr")
                    if (looksLikeClient) found.add(item)
                    else {
                        val keys = item.keys()
                        while (keys.hasNext()) walk(item.opt(keys.next()), depth + 1)
                    }
                }
            }
        }
        walk(value, 0)
        return found
    }

    private fun readLegacyInventory(): JSONArray {
        val result = JSONArray()
        // The Linux reference uses F6640-compatible legacy inventory endpoints.
        // HV3601P is not explicitly mapped in that project, so these are best-effort
        // probes; failure must not invalidate a successful topology snapshot.
        try { getText("/?_type=menuView&_tag=localNetStatus&_=${System.currentTimeMillis()}") } catch (_: Exception) { }
        val endpoints = listOf(
            Triple("wlan_client_stat_lua.lua", "OBJ_WLAN_AD_ID", "Wi-Fi"),
            Triple("accessdev_landevs_lua.lua", "OBJ_ACCESSDEV_ID", "LAN")
        )
        for ((script, objectName, kind) in endpoints) {
            try {
                val xml = getText("/?_type=menuData&_tag=$script&_=${System.currentTimeMillis()}")
                val rows = parseZteInstances(xml, objectName)
                for (row in rows) {
                    val mac = firstValue(row, "MACAddress", "MacAddr", "MAC")
                    if (mac.isBlank()) continue
                    val active = firstValue(row, "Active", "Status").lowercase()
                    if (active in listOf("0", "false", "no", "offline", "disconnected")) continue
                    result.put(JSONObject()
                        .put("name", firstValue(row, "HostName", "DeviceName", "Host", "Name").ifBlank { "Thiết bị không tên" })
                        .put("ip", firstValue(row, "IPAddress", "IpAddr", "IP"))
                        .put("mac", mac)
                        .put("kind", kind)
                        .put("band", if (kind == "LAN") "LAN" else firstValue(row, "SSID", "SSIDName", "AliasName").ifBlank { "Wi-Fi" })
                        .put("rssi", firstValue(row, "Rssi", "RSSI"))
                        .put("snr", firstValue(row, "SNR"))
                        .put("mode", firstValue(row, "WirelessMode", "Mode"))
                        .put("channel", firstValue(row, "Channel"))
                        .put("txRate", firstValue(row, "TxRateBps"))
                        .put("rxRate", firstValue(row, "RxRateBps"))
                        .put("time", firstValue(row, "AssocTime")))
                }
            } catch (_: Exception) {
                // Keep topology/popup data usable if a firmware does not implement an endpoint.
            }
        }
        return result
    }

    private fun parseZteInstances(xml: String, objectName: String): List<Map<String, String>> {
        if (xml.isBlank()) throw IllegalStateException("XML rỗng")
        val trimmed = xml.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        if (!trimmed.startsWith("<")) throw IllegalStateException("Dữ liệu không phải XML")
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(xml.reader())
        val rows = mutableListOf<Map<String, String>>()
        var inTarget = false
        var inInstance = false
        var key = ""
        var row = linkedMapOf<String, String>()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name.substringAfter(':')) {
                    objectName -> inTarget = true
                    "Instance" -> if (inTarget) { inInstance = true; row = linkedMapOf() }
                    "ParaName" -> if (inInstance) key = parser.nextText().trim()
                    "ParaValue" -> if (inInstance && key.isNotBlank()) {
                        row[key] = parser.nextText().trim()
                        key = ""
                    }
                }
                XmlPullParser.END_TAG -> when (parser.name.substringAfter(':')) {
                    "Instance" -> if (inInstance) { rows.add(row.toMap()); inInstance = false }
                    objectName -> inTarget = false
                }
            }
            event = parser.next()
        }
        logDiag("RouterInfo XML parsed: object=$objectName instances=${rows.size}")
        return rows
    }

    private fun firstValue(row: Map<String, String>, vararg keys: String): String =
        keys.firstNotNullOfOrNull { key -> row[key]?.takeIf { it.isNotBlank() } }.orEmpty()

    private fun normalizeMac(value: String): String = value.uppercase().filter { it.isLetterOrDigit() }

    private fun inventoryCount(items: JSONArray, kind: String): Int {
        var count = 0
        for (i in 0 until items.length()) if (items.optJSONObject(i)?.optString("kind") == kind) count++
        return count
    }

    private fun getJson(path: String, stage: String = "API"): JSONObject = parseJson(getText(path), stage)

    private fun parseJson(raw: String, stage: String): JSONObject {
        val trimmed = raw.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        if (!trimmed.startsWith("{")) {
            val preview = trimmed.take(140).replace('\n', ' ').replace('\r', ' ')
            throw IllegalStateException("Phản hồi $stage không phải JSON (đầu phản hồi: $preview)")
        }
        return try { JSONObject(trimmed) }
        catch (e: Exception) { throw IllegalStateException("JSON $stage không hợp lệ: ${e.message}", e) }
    }

    /** Returns true when the Router HTTP service responds after a reboot. */
    fun isRouterReachable(): Boolean = try {
        getText("/")
        true
    } catch (_: Exception) {
        false
    }

    private fun getText(path: String): String = request("GET", path, null)

    private fun getXml(path: String): String = request(
        "GET",
        path,
        null,
        mapOf("Accept" to "application/xml, text/xml, */*; q=0.01")
    )

    private fun readHv3601pWorkMode(): String {
        val page = getText(
            "/?_type=menuView&_tag=mpworkmode&Menu3Location=0&_=${System.currentTimeMillis()}"
        )
        if (page.isBlank()) {
            throw IllegalStateException("Không khởi tạo được trang Work Mode")
        }
        logDiag("RouterInfo stage=mpworkmode-page complete: responseLength=${page.length}")

        val xml = getXml(
            "/?_type=menuData&_tag=multiap_work_mode_lua.lua&_=${System.currentTimeMillis()}"
        )
        val instance = parseZteInstances(xml, "OBJ_MAWORKMODE_ID").firstOrNull()
            ?: throw IllegalStateException(
                "không tìm thấy OBJ_MAWORKMODE_ID; responseLength=${xml.length}; hasObject=${xml.contains("OBJ_MAWORKMODE_ID")}"
            )

        // CurrentWorkMode is the selected mode in the Web UI. ShowWorkMode is
        // retained as a firmware-compatible fallback.
        val code = firstValue(instance, "CurrentWorkMode")
            .ifBlank { firstValue(instance, "ShowWorkMode") }
            .trim()
        if (code.isBlank()) {
            throw IllegalStateException("OBJ_MAWORKMODE_ID không có CurrentWorkMode/ShowWorkMode")
        }
        logDiag("RouterInfo HV3601P Work Mode read from XML: code=$code")
        return code
    }

    private fun displayHv3601pWorkMode(code: String): String = when (code.trim().lowercase()) {
        "controller_bridge" -> "Controller(Bridge)"
        "controller_router" -> "Controller(Router)"
        "agent" -> "Agent"
        "repeater" -> "Repeater"
        "router" -> "Router"
        "auto_dhcp" -> "Mesh Auto(DHCP)"
        "auto_ppp" -> "Mesh Auto(PPP)"
        "auto_bridge" -> "Mesh Auto(Bridge)"
        "auto_router" -> "Mesh Auto(Router)"
        else -> code
    }

    private fun postJson(path: String, values: Map<String, String>): JSONObject {
        val body = values.entries.joinToString("&") { (k, v) ->
            URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
        }
        return parseJson(request("POST", path, body), "POST ${path.substringAfter("_tag=", path)}")
    }

    private fun postForm(path: String, values: Map<String, String>): String {
        val body = values.entries.joinToString("&") { (k, v) ->
            URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
        }
        return request(
            "POST",
            path,
            body,
            mapOf("Accept" to "application/xml, text/xml, */*; q=0.01")
        )
    }

    private fun request(method: String, path: String, body: String?, extraHeaders: Map<String, String> = emptyMap()): String {
        val url = URL(baseUrl.trimEnd('/') + path)
        val connection = (url.openConnection() as HttpURLConnection)
        val apiName = path.substringAfter("_tag=", path.substringBefore('?')).substringBefore('&').ifBlank { "root" }
        val diagnosticName = apiName
        val uri = url.toURI()
        val sidBefore = cookieValue("SID_HTTPS_")
        try {
            connection.requestMethod = method
            connection.connectTimeout = 8000
            connection.readTimeout = 12000
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json, text/javascript, */*; q=0.01")
            connection.setRequestProperty("X-Requested-With", "XMLHttpRequest")
            connection.setRequestProperty("Referer", baseUrl)
            connection.setRequestProperty("Origin", baseUrl.trimEnd('/'))
            connection.setRequestProperty("Cache-Control", "no-cache")
            extraHeaders.forEach { (name, value) -> connection.setRequestProperty(name, value) }
            val outgoingCookies = cookies.get(uri, emptyMap())
            outgoingCookies.forEach { (k, values) -> values.forEach { connection.addRequestProperty(k, it) } }
            logDiag("HTTP request: api=$diagnosticName method=$method path=${safePath(path)} cookieNames=${cookieNames(outgoingCookies)} markerPresent=${hasCookie(outgoingCookies, "_TESTCOOKIESUPPORT_HTTPS_")} sidPresent=${hasCookie(outgoingCookies, "SID_HTTPS_")} sidInStore=${sidBefore.isNotBlank()} accept=${connection.getRequestProperty("Accept")} xRequestedWith=${connection.getRequestProperty("X-Requested-With")} contentType=${if (body == null) "none" else "application/x-www-form-urlencoded"} bodyLength=${body?.length ?: 0}")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val responseHeaders = connection.headerFields.filterKeys { it != null }
            val setCookieDetails = responseCookieDetails(responseHeaders)
            cookies.put(uri, responseHeaders)
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val contentType = connection.contentType.orEmpty().substringBefore(';')
            val sessionTimeout = text.contains("SessionTimeout", ignoreCase = true)
            val xmlLike = text.trimStart('\uFEFF', ' ', '\t', '\r', '\n').startsWith("<")
            val sidAfter = cookieValue("SID_HTTPS_")
            logDiag("HTTP response: api=$diagnosticName http=$code contentType=$contentType bodyLength=${text.length} xmlLike=$xmlLike sessionTimeout=$sessionTimeout setCookie=$setCookieDetails sidStoredAfter=${sidAfter.isNotBlank()} sidChanged=${sidBefore.isNotBlank() && sidAfter.isNotBlank() && sidBefore != sidAfter} cookieStore=${cookieStoreSummary()}")
            if (xmlLike || sessionTimeout || code !in 200..299) {
                logDiag("HTTP safeBody: api=$diagnosticName body=${safeResponsePreview(text)}")
            }
            if (code !in 200..299) throw IllegalStateException("Router HTTP $code: ${text.take(250)}")
            return text
        } catch (e: Exception) {
            // Never log exception messages: some implementations include URLs, headers or payloads.
            logDiag("HTTP failure: api=$diagnosticName exception=${e.javaClass.simpleName}")
            throw e
        } finally { connection.disconnect() }
    }

    private fun logDiag(message: String) { Log.i(DIAGNOSTIC_TAG, message) }

    private fun safeHost(value: String): String = try { URL(value).host } catch (_: Exception) { "unknown" }

    private fun safePath(path: String): String = path.substringBefore('?').take(160)

    private fun cookieValue(name: String): String = cookies.cookieStore.cookies.firstOrNull { it.name.equals(name, true) }?.value.orEmpty()

    private fun cookieStoreSummary(): String = cookies.cookieStore.cookies.joinToString(prefix = "[", postfix = "]") { cookie ->
        "${cookie.name}(secure=${cookie.secure},httpOnly=${cookie.isHttpOnly},path=${cookie.path ?: ""},domain=${cookie.domain ?: ""},version=${cookie.version},expired=${cookie.hasExpired()},maxAge=${cookie.maxAge})"
    }

    /** Preserve XML structure/status fields while redacting all potentially sensitive values. */
    private fun safeResponsePreview(raw: String): String {
        var safe = raw.replace(Regex("(?is)(<(?:ParaValue|Password|Username|sess_token|_sessionTOKEN|login_token|SID_HTTPS_)[^>]*>).*?(</(?:ParaValue|Password|Username|sess_token|_sessionTOKEN|login_token|SID_HTTPS_)>)"), "$1[REDACTED]$2")
        safe = safe.replace(Regex("""(?i)("(?:password|username|sess_token|token|sid|cookie)"\s*:\s*")[^"]*(")"""), "$1[REDACTED]$2")
        safe = safe.replace(Regex("""(?i)(password|username|sess_token|token|sid|cookie)=([^&\s]+)"""), "$1=[REDACTED]")
        return safe.replace('\n', ' ').replace('\r', ' ').take(1200)
    }

    private fun responseCookieDetails(headers: Map<String?, List<String>>): String {
        val details = headers.entries.filter { it.key.equals("Set-Cookie", true) || it.key.equals("Set-Cookie2", true) }
            .flatMap { it.value.orEmpty() }.mapNotNull { raw ->
                try {
                    val parsed = HttpCookie.parse(raw).firstOrNull() ?: return@mapNotNull null
                    "${parsed.name}(secure=${parsed.secure},httpOnly=${parsed.isHttpOnly},path=${parsed.path ?: ""},domain=${parsed.domain ?: ""},version=${parsed.version},discard=${parsed.discard},maxAge=${parsed.maxAge})"
                } catch (_: Exception) {
                    raw.substringBefore('=').trim().takeIf { it.isNotBlank() }?.let { "$it(attributes=parseFailed)" }
                }
            }
        return details.distinct().toString()
    }

    /** Log cookie names/presence only. Never log cookie values, SID, credentials or tokens. */
    private fun cookieNames(headers: Map<String, List<String>>): List<String> = headers.entries
        .filter { it.key.equals("Cookie", true) || it.key.equals("Cookie2", true) }
        .flatMap { it.value }
        .flatMap { header -> header.split(';') }
        .map { it.trim().substringBefore('=').trim() }
        .filter { it.isNotBlank() }
        .distinct()

    private fun hasCookie(headers: Map<String, List<String>>, name: String): Boolean =
        cookieNames(headers).any { it.equals(name, true) }

    private fun responseCookieNames(headers: Map<String?, List<String>>): List<String> = headers.entries
        .filter { it.key.equals("Set-Cookie", true) || it.key.equals("Set-Cookie2", true) }
        .flatMap { it.value.orEmpty() }
        .map { it.substringBefore(';').substringBefore('=').trim() }
        .filter { it.isNotBlank() }
        .distinct()

    private fun cookieStoreHas(name: String): Boolean =
        cookies.cookieStore.cookies.any { it.name.equals(name, true) }

    private companion object {
        const val DIAGNOSTIC_TAG = "ZteApiDiag"
    }

    private fun extractXmlValue(xml: String): String = Regex("<ajax_response_xml_root>\\s*(.*?)\\s*</ajax_response_xml_root>", RegexOption.DOT_MATCHES_ALL)
        .find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty()

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    /** Read-only Local Network > Status APIs. Capture verified on HV3601P V9.3 FPT only. */
    fun readLocalNetworkStatus(): JSONObject {
        if (modelKey == RouterDefaults.F6601P) return readF6601pLocalNetworkStatus()
        if (modelKey != RouterDefaults.HV3601P) {
            return JSONObject().put(
                "error",
                "Local Network Status hiện chỉ hỗ trợ HV3601P V9.3 FPT. F6601P chưa được tích hợp."
            )
        }
        val result = JSONObject()
        val errors = JSONObject()
        val wlanAccessPoints = mutableListOf<Map<String, String>>()
        val wlanDrivers = mutableListOf<Map<String, String>>()
        val wlanBands = mutableMapOf<String, String>()

        // Match the Web UI navigation sequence: initialize Local Network > Status first.
        try {
            getText("/?_type=menuView&_tag=localNetStatus&Menu3Location=0&_=${System.currentTimeMillis()}")
        } catch (e: Exception) {
            errors.put("page", e.message ?: "Không mở được Local Network Status")
        }

        try {
            val xml = getXml("/?_type=menuData&_tag=wlan_status_lua.lua&_=${System.currentTimeMillis()}")
            wlanAccessPoints.addAll(parseZteInstances(xml, "OBJ_WLANAP_ID"))
            wlanDrivers.addAll(parseZteInstances(xml, "OBJ_WLANCONFIGDRV_ID"))
            for (row in parseZteInstances(xml, "OBJ_WLANSETTING_ID")) {
                val id = firstValue(row, "_InstID")
                val band = firstValue(row, "Band")
                if (id.isNotBlank() && band.isNotBlank()) wlanBands[id] = band
            }
            val driverById = wlanDrivers.associateBy { firstValue(it, "_InstID") }
            val wlan = JSONArray()
            for (row in wlanAccessPoints) {
                val id = firstValue(row, "_InstID")
                val driver = driverById[id].orEmpty()
                val wlanViewName = firstValue(row, "WLANViewName")
                val alias = firstValue(row, "Alias")
                val item = JSONObject()
                    .put("id", id)
                    .put("alias", alias)
                    .put("ssid", firstValue(row, "ESSID").ifBlank { alias })
                    .put("enabled", firstValue(row, "Enable") == "1")
                    .put("band", wlanBands[wlanViewName].orEmpty())
                    .put("bssid", firstValue(driver, "Bssid"))
                    .put("radioOn", firstValue(driver, "RealRF") == "1")
                    .put("channel", firstValue(driver, "ChannelInUsed").let { if (it == "0") "N/A" else it })
                    .put("encryption", localEncryptionLabel(row))
                    .put("packetsReceived", firstValue(driver, "TotalPacketsReceived"))
                    .put("packetsSent", firstValue(driver, "TotalPacketsSent"))
                    .put("bytesReceived", firstValue(driver, "TotalBytesReceived"))
                    .put("bytesSent", firstValue(driver, "TotalBytesSent"))
                wlan.put(item)
            }
            result.put("wlan", wlan)
        } catch (e: Exception) {
            errors.put("wlan", e.message ?: "Không đọc được WLAN Status")
            result.put("wlan", JSONArray())
        }

        try {
            val xml = getXml("/?_type=menuData&_tag=eth_lanstatus_lua.lua&_=${System.currentTimeMillis()}")
            val ports = parseZteInstances(xml, "OBJ_ETH_ID")
            val addresses = parseZteInstances(xml, "OBJ_WANLAN_ID").associateBy { firstValue(it, "_InstID") }
            val lan = JSONArray()
            for (row in ports) {
                val address = addresses[firstValue(row, "_InstID")].orEmpty()
                val status = firstValue(row, "Status")
                lan.put(JSONObject()
                    .put("name", firstValue(row, "AliasName"))
                    .put("status", if (status.equals("Up", true)) "Up" else "No Link")
                    .put("linkSpeed", firstValue(row, "LinkSpeed"))
                    .put("duplex", firstValue(row, "LinkDuplex"))
                    .put("mac", firstValue(row, "MACAddress"))
                    .put("ip", firstValue(address, "IPAddress"))
                    .put("ipv6", firstValue(address, "IPv6Addr"))
                    .put("bytesReceived", firstValue(row, "BytesReceived"))
                    .put("bytesSent", firstValue(row, "BytesSent")))
            }
            result.put("lanPorts", lan)
        } catch (e: Exception) {
            errors.put("lanPorts", e.message ?: "Không đọc được LAN Status")
            result.put("lanPorts", JSONArray())
        }

        try {
            val xml = getXml("/?_type=menuData&_tag=accessdev_ssiddev_lua.lua&_=${System.currentTimeMillis()}")
            val rows = parseZteInstances(xml, "OBJ_ACCESSDEV_ID")
            val clients = JSONArray()
            for (row in rows) {
                val alias = firstValue(row, "AliasName")
                val ssidInfo = wlanAccessPoints.firstOrNull { firstValue(it, "Alias") == alias }
                val band = ssidInfo?.let { wlanBands[firstValue(it, "WLANViewName")].orEmpty() }.orEmpty()
                clients.put(JSONObject()
                    .put("name", firstValue(row, "HostName").ifBlank { "Thiết bị không tên" })
                    .put("ip", firstValue(row, "IPAddress"))
                    .put("ipv6", firstValue(row, "IPV6Address"))
                    .put("mac", firstValue(row, "MACAddress"))
                    .put("ssidAlias", alias)
                    .put("ssid", ssidInfo?.let { firstValue(it, "ESSID") }.orEmpty())
                    .put("band", band))
            }
            result.put("wlanClients", clients)
        } catch (e: Exception) {
            errors.put("wlanClients", e.message ?: "Không đọc được WLAN Client Status")
            result.put("wlanClients", JSONArray())
        }

        try {
            val xml = getXml("/?_type=menuData&_tag=accessdev_landevs_lua.lua&_=${System.currentTimeMillis()}")
            val rows = parseZteInstances(xml, "OBJ_ACCESSDEV_ID")
            val clients = JSONArray()
            for (row in rows) {
                clients.put(JSONObject()
                    .put("name", firstValue(row, "HostName").ifBlank { "Thiết bị không tên" })
                    .put("ip", firstValue(row, "IPAddress"))
                    .put("ipv6", firstValue(row, "IPV6Address"))
                    .put("mac", firstValue(row, "MACAddress"))
                    .put("port", firstValue(row, "AliasName")))
            }
            result.put("lanClients", clients)
        } catch (e: Exception) {
            errors.put("lanClients", e.message ?: "Không đọc được LAN Client Status")
            result.put("lanClients", JSONArray())
        }

        result.put("errors", errors)
            .put("timestamp", System.currentTimeMillis())
            .put("success", errors.length() < 4)
        return result
    }


    /** Read-only Local Network > Status APIs captured from Viettel F6601P Web UI.
     * This deliberately uses GET endpoints only; no configuration or apply actions are called.
     */
    private fun readF6601pLocalNetworkStatus(): JSONObject {
        val result = JSONObject()
        val errors = JSONObject()
        val wlanRows = mutableListOf<Map<String, String>>()
        val driverRows = mutableListOf<Map<String, String>>()
        val bandByView = mutableMapOf<String, String>()

        try {
            getText("/?_type=menuView&_tag=localNetStatus&Menu3Location=0&_=${System.currentTimeMillis()}")
        } catch (e: Exception) {
            errors.put("page", e.message ?: "Không mở được Local Network Status")
        }

        try {
            val xml = getXml("/?_type=menuData&_tag=wlan_wlanstatus_lua.lua&_=${System.currentTimeMillis()}")
            wlanRows.addAll(parseZteInstances(xml, "OBJ_WLANAP_ID"))
            driverRows.addAll(parseZteInstances(xml, "OBJ_WLANCONFIGDRV_ID"))
            for (row in parseZteInstances(xml, "OBJ_WLANSETTING_ID")) {
                val id = firstValue(row, "_InstID")
                val band = firstValue(row, "Band")
                if (id.isNotBlank()) bandByView[id] = band
            }
            val driverById = driverRows.associateBy { firstValue(it, "WLANViewName") }
            val wlan = JSONArray()
            for (row in wlanRows) {
                val view = firstValue(row, "WLANViewName")
                val driver = driverById[view].orEmpty()
                val encryption = localEncryptionLabel(row)
                wlan.put(JSONObject()
                    .put("id", firstValue(row, "_InstID"))
                    .put("alias", firstValue(row, "Alias"))
                    .put("ssid", firstValue(row, "ESSID").ifBlank { firstValue(row, "Alias") })
                    .put("enabled", firstValue(row, "Enable") == "1")
                    .put("band", bandByView[view].orEmpty())
                    .put("bssid", firstValue(driver, "Bssid"))
                    .put("radioOn", firstValue(driver, "RealRF") == "1")
                    .put("channel", firstValue(driver, "ChannelInUsed").let { if (it.isBlank() || it == "0") "N/A" else it })
                    .put("encryption", encryption)
                    .put("packetsReceived", firstValue(driver, "TotalPacketsReceived"))
                    .put("packetsSent", firstValue(driver, "TotalPacketsSent"))
                    .put("bytesReceived", firstValue(driver, "TotalBytesReceived"))
                    .put("bytesSent", firstValue(driver, "TotalBytesSent")))
            }
            result.put("wlan", wlan)
        } catch (e: Exception) {
            errors.put("wlan", e.message ?: "Không đọc được WLAN Status")
            result.put("wlan", JSONArray())
        }

        // F6601P LAN Information uses the legacy PON_PORT_BASIC_STATUS object.
        try {
            val xml = getXml("/?_type=menuData&_tag=status_lan_info_lua.lua&_=${System.currentTimeMillis()}")
            val rows = parseZteInstances(xml, "OBJ_PON_PORT_BASIC_STATUS_ID")
            val ports = JSONArray()
            rows.forEachIndexed { index, row ->
                val rawStatus = firstValue(row, "Status")
                val speed = firstValue(row, "Speed")
                val duplex = firstValue(row, "Duplex")
                val up = rawStatus == "0"
                val status = when (rawStatus) { "0" -> "Up"; "1" -> "No Link"; "2" -> "Error"; "3" -> "Disabled"; else -> "Unknown" }
                ports.put(JSONObject()
                    .put("name", "LAN${index + 1}")
                    .put("status", status)
                    .put("linkSpeed", if (up) speed else "")
                    .put("duplex", if (up) "$duplex Duplex" else "")
                    .put("bytesReceived", firstValue(row, "InBytes"))
                    .put("bytesSent", firstValue(row, "OutBytes"))
                    .put("packetsReceived", firstValue(row, "InPkts"))
                    .put("packetsSent", firstValue(row, "OutPkts"))
                    .put("errorsReceived", firstValue(row, "InError"))
                    .put("errorsSent", firstValue(row, "OutError")))
            }
            result.put("lanPorts", ports)
        } catch (e: Exception) {
            errors.put("lanPorts", e.message ?: "Không đọc được LAN Information")
            result.put("lanPorts", JSONArray())
        }

        try {
            val xml = getXml("/?_type=menuData&_tag=wlan_client_stat_lua.lua&_=${System.currentTimeMillis()}")
            val rows = parseZteInstances(xml, "OBJ_WLAN_AD_ID")
            val apById = wlanRows.associateBy { firstValue(it, "_InstID") }
            val clients = JSONArray()
            rows.forEach { row ->
                val alias = firstValue(row, "AliasName")
                val ap = apById.values.firstOrNull { firstValue(it, "Alias") == alias }
                clients.put(JSONObject()
                    .put("name", firstValue(row, "HostName").ifBlank { "Thiết bị không tên" })
                    .put("ip", firstValue(row, "IPAddress"))
                    .put("ipv6", firstValue(row, "IPV6Address"))
                    .put("mac", firstValue(row, "MACAddress"))
                    .put("ssidAlias", alias)
                    .put("ssid", firstValue(ap.orEmpty(), "ESSID"))
                    .put("band", bandByView[firstValue(ap.orEmpty(), "WLANViewName")].orEmpty()))
            }
            result.put("wlanClients", clients)
        } catch (e: Exception) {
            errors.put("wlanClients", e.message ?: "Không đọc được WLAN Client Status")
            result.put("wlanClients", JSONArray())
        }

        try {
            val xml = getXml("/?_type=menuData&_tag=accessdev_landevs_lua.lua&_=${System.currentTimeMillis()}")
            val rows = parseZteInstances(xml, "OBJ_ACCESSDEV_ID")
            val clients = JSONArray()
            rows.forEach { row ->
                clients.put(JSONObject()
                    .put("name", firstValue(row, "HostName").ifBlank { "Thiết bị không tên" })
                    .put("ip", firstValue(row, "IPAddress"))
                    .put("ipv6", firstValue(row, "IPV6Address"))
                    .put("mac", firstValue(row, "MACAddress"))
                    .put("port", firstValue(row, "AliasName")))
            }
            result.put("lanClients", clients)
        } catch (e: Exception) {
            errors.put("lanClients", e.message ?: "Không đọc được LAN Client Status")
            result.put("lanClients", JSONArray())
        }

        result.put("errors", errors)
            .put("timestamp", System.currentTimeMillis())
            .put("success", errors.length() < 4)
            .put("model", "F6601P")
            .put("readOnly", true)
        return result
    }



    /** HV3601P V9.3 FPT LAN page: Allocated Address and read-only DHCP Server. */
    fun readHv3601pLanManagement(): JSONObject {
        require(modelKey != RouterDefaults.F6601P) { "API LAN HV3601P không dùng cho F6601P." }
        val page = getText("/?_type=menuView&_tag=lanMgrIpv4&Menu3Location=0&_=${System.currentTimeMillis()}")
        if (page.isBlank()) throw IllegalStateException("Không mở được trang LAN của HV3601P.")
        val errors = JSONObject()
        val leases = JSONArray()
        try {
            val xml = getXml("/?_type=menuData&_tag=dhcp4s_dhcphostinfo_m.lua&_=${System.currentTimeMillis()}")
            for (row in parseZteInstances(xml, "OBJ_DHCPHOSTINFO_ID")) {
                leases.put(JSONObject()
                    .put("id", firstValue(row, "_InstID"))
                    .put("hostName", firstValue(row, "HostName"))
                    .put("mac", firstValue(row, "MACAddr"))
                    .put("ip", firstValue(row, "IPAddr"))
                    .put("port", firstValue(row, "PhyPortName"))
                    .put("expires", firstValue(row, "ExpiredTime")))
            }
        } catch (e: Exception) {
            errors.put("leases", e.message ?: "Không đọc được Allocated Address (DHCP)")
        }

        var cfg = JSONObject()
        try {
            val xml = getXml("/?_type=menuData&_tag=dhcp4s_dhcpbasiccfg_lua.lua&_=${System.currentTimeMillis()}")
            val row = parseZteInstances(xml, "OBJ_Br0AndDhcpsHosCfg_ID").firstOrNull().orEmpty()
            cfg = JSONObject()
                .put("enabled", firstValue(row, "ServerEnable") == "1")
                .put("ipAddress", firstValue(row, "IPAddr"))
                .put("subnetMask", firstValue(row, "SubnetMask").ifBlank { firstValue(row, "SubMask") })
                .put("minAddress", firstValue(row, "MinAddress"))
                .put("maxAddress", firstValue(row, "MaxAddress"))
                .put("dnsServerSource", firstValue(row, "DnsServerSource"))
                .put("dnsServer1", firstValue(row, "DNSServer1"))
                .put("dnsServer2", firstValue(row, "DNSServer2"))
                .put("leaseTime", firstValue(row, "LeaseTime"))
        } catch (e: Exception) {
            errors.put("dhcpServer", e.message ?: "Không đọc được DHCP Server")
        }

        return JSONObject()
            .put("success", errors.length() == 0)
            .put("errors", errors)
            .put("leases", leases)
            .put("dhcpServer", cfg)
            .put("timestamp", System.currentTimeMillis())
            .put("model", "HV3601P")
            .put("readOnlySections", JSONArray().put("dhcpServer"))
    }

    /** F6601P LAN management APIs. DHCP Server and DHCP Port Control are strictly read-only. */
    fun readF6601pLanManagement(): JSONObject {
        require(modelKey == RouterDefaults.F6601P) { "LAN Management chỉ hỗ trợ F6601P." }
        val pageToken = openF6601pLanPage()
        val errors = JSONObject()

        val leases = JSONArray()
        try {
            val xml = getXml("/?_type=menuData&_tag=Localnet_LanMgrIpv4_DHCPHostInfo_lua.lua&_=${System.currentTimeMillis()}")
            for (row in parseZteInstances(xml, "OBJ_DHCPHOSTINFO_ID")) {
                leases.put(JSONObject()
                    .put("id", firstValue(row, "_InstID"))
                    .put("port", firstValue(row, "PhyPortName"))
                    .put("ip", firstValue(row, "IPAddr"))
                    .put("expires", firstValue(row, "ExpiredTime"))
                    .put("mac", firstValue(row, "MACAddr"))
                    .put("hostName", firstValue(row, "HostName")))
            }
        } catch (e: Exception) {
            errors.put("leases", e.message ?: "Không đọc được Allocated Address (DHCP)")
        }

        var dhcpServer = JSONObject()
        try {
            // Reuse the token from the page opened above for this same LAN page/session.
            val xml = getXml("/?_type=menuData&_tag=Localnet_LanMgrIpv4_DHCPBasicCfg_lua.lua&_=${System.currentTimeMillis()}")
            val cfg = parseZteInstances(xml, "OBJ_Br0AndDhcpsHosCfg_ID").firstOrNull()
                ?: throw IllegalStateException("Không tìm thấy OBJ_Br0AndDhcpsHosCfg_ID trong DHCP Server response")
            val dns = parseZteInstances(xml, "OBJ_LANDNS_ID").firstOrNull().orEmpty()
            val encodedNames = Regex("""<encode>\s*([^<]+?)\s*</encode>""", RegexOption.IGNORE_CASE)
                .find(xml)?.groupValues?.getOrNull(1).orEmpty()
                .split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
            val decodeErrors = JSONObject()
            fun decoded(name: String): String {
                val raw = cfg[name].orEmpty()
                if (raw.isBlank()) return ""
                // Honor the firmware's encode declaration; never decrypt unmarked fields.
                if (name !in encodedNames) return raw
                return try { decodeF6601pParameter(raw, pageToken) }
                catch (e: Exception) {
                    decodeErrors.put(name, e.message ?: "Không giải mã được trường $name")
                    ""
                }
            }
            val enabledValue = firstValue(cfg, "ServerEnable")
            dhcpServer = JSONObject()
                .put("enabled", enabledValue == "1")
                .put("enabledKnown", enabledValue == "0" || enabledValue == "1")
                .put("domainName", firstValue(cfg, "DomainName"))
                .put("subnetMask", firstValue(cfg, "SubnetMask").ifBlank { firstValue(cfg, "SubMask") })
                .put("leaseTime", firstValue(cfg, "LeaseTime"))
                .put("ipAddress", decoded("IPAddr"))
                .put("minAddress", decoded("MinAddress"))
                .put("maxAddress", decoded("MaxAddress"))
                .put("dnsServer1", decoded("DNSServer1"))
                .put("dnsServer2", decoded("DNSServer2"))
                .put("dnsServerSource", firstValue(cfg, "DnsServerSource"))
                .put("ipv4DnsOrigin", firstValue(dns, "Ipv4DnsOrigin"))
                .put("ipv4AssignLanIp", firstValue(dns, "IPv4AssignLANIP"))
                .put("ipv6DnsOrigin", firstValue(dns, "Ipv6DnsOrigin"))
                .put("ipv6AssignLanIp", firstValue(dns, "IPv6AssignLANIP"))
                .put("encodedFields", JSONArray(encodedNames.toList()))
                .put("decodeErrors", decodeErrors)
        } catch (e: Exception) {
            errors.put("dhcpServer", e.message ?: "Không đọc được DHCP Server")
        }

        val bindings = JSONArray()
        try {
            val xml = getXml("/?_type=menuData&_tag=Localnet_LanMgrIpv4_DHCPStaticRule_lua.lua&_=${System.currentTimeMillis()}")
            for (row in parseZteInstances(xml, "OBJ_DHCPBIND_ID")) {
                bindings.put(JSONObject()
                    .put("id", firstValue(row, "_InstID"))
                    .put("name", firstValue(row, "Name"))
                    .put("ip", firstValue(row, "IPAddr"))
                    .put("mac", firstValue(row, "MACAddr")))
            }
        } catch (e: Exception) {
            errors.put("bindings", e.message ?: "Không đọc được DHCP Binding")
        }

        val ports = JSONArray()
        try {
            val xml = getXml("/?_type=menuData&_tag=Localnet_LanDevDHCPSource_lua.lua&_=${System.currentTimeMillis()}")
            for (row in parseZteInstances(xml, "OBJ_LANDEVDHCPSOURCE_ID")) {
                ports.put(JSONObject()
                    .put("id", firstValue(row, "_InstID"))
                    .put("port", firstValue(row, "VendorClassID"))
                    .put("procFlag", firstValue(row, "ProcFlag")))
            }
        } catch (e: Exception) {
            errors.put("portControl", e.message ?: "Không đọc được DHCP Port Control")
        }

        return JSONObject()
            .put("success", errors.length() == 0)
            .put("errors", errors)
            .put("leases", leases)
            .put("dhcpServer", dhcpServer)
            .put("bindings", bindings)
            .put("portControl", ports)
            .put("timestamp", System.currentTimeMillis())
            .put("model", "F6601P")
            .put("readOnlySections", JSONArray().put("dhcpServer").put("portControl"))
    }

    /** DHCP Binding Add/Edit/Delete using the separately captured F6601P Web UI actions. */
    fun applyF6601pDhcpBinding(action: String, payload: JSONObject): JSONObject {
        require(modelKey == RouterDefaults.F6601P) { "DHCP Binding chỉ hỗ trợ F6601P." }
        val pageToken = openF6601pLanPage()
        val name = payload.optString("name").trim()
        val ip = payload.optString("ip").trim()
        val mac = payload.optString("mac").trim()
        val values = linkedMapOf<String, String>()
        when (action) {
            "addBinding" -> {
                require(name.isNotBlank() && name.length <= 64) { "Name bắt buộc (tối đa 64 ký tự)." }
                require(validIpv4(ip)) { "IP Address không hợp lệ." }
                require(Regex("(?i)^[0-9a-f]{2}(:[0-9a-f]{2}){5}$").matches(mac)) { "MAC Address không hợp lệ." }
                values.putAll(linkedMapOf(
                    "IF_ACTION" to "Apply", "_InstID" to "-1",
                    "MACAddr" to mac, "IPAddr" to ip, "Name" to name,
                    "Btn_cancel_DHCPStaticRule" to "", "Btn_apply_DHCPStaticRule" to ""
                ))
            }
            "editBinding" -> {
                val id = payload.optString("id").trim()
                require(id.startsWith("DEV.")) { "DHCP Binding ID không hợp lệ." }
                require(name.isNotBlank() && name.length <= 64) { "Name bắt buộc (tối đa 64 ký tự)." }
                require(validIpv4(ip)) { "IP Address không hợp lệ." }
                require(Regex("(?i)^[0-9a-f]{2}(:[0-9a-f]{2}){5}$").matches(mac)) { "MAC Address không hợp lệ." }
                values.putAll(linkedMapOf(
                    "IF_ACTION" to "Apply", "_InstID" to id,
                    "MACAddr" to mac, "IPAddr" to ip, "Name" to name,
                    "Btn_cancel_DHCPStaticRule" to "", "Btn_apply_DHCPStaticRule" to ""
                ))
            }
            "deleteBinding" -> {
                val id = payload.optString("id").trim()
                require(id.startsWith("DEV.")) { "DHCP Binding ID không hợp lệ." }
                values.putAll(linkedMapOf(
                    "IF_ACTION" to "Delete", "_InstID" to id,
                    "MACAddr" to mac, "IPAddr" to ip, "Name" to name,
                    "Btn_cancel_DHCPStaticRule" to "", "Btn_apply_DHCPStaticRule" to ""
                ))
            }
            else -> throw IllegalArgumentException("Thao tác DHCP Binding không hợp lệ.")
        }
        values["_sessionTOKEN"] = pageToken
        val body = values.entries.joinToString("&") { (k, v) ->
            URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
        }
        val response = request("POST", "/?_type=menuData&_tag=Localnet_LanMgrIpv4_DHCPStaticRule_lua.lua",
            body, mapOf("Accept" to "application/xml, text/xml, */*; q=0.01", "Check" to createZteCheckHeader(body)))
        validateZteApplyResponse(response, "DHCP Binding")
        return readF6601pLanManagement().put("message", "Router đã xác nhận thao tác DHCP Binding.")
    }

    /** Mirrors the F6601P Web UI getDecodeValue/decodeParaValue implementation. */
    private fun decodeF6601pParameter(encoded: String, sessionTmpToken: String): String {
        require(sessionTmpToken.isNotBlank()) { "Thiếu token giải mã F6601P" }
        val keyBytes = MessageDigest.getInstance("SHA-256").digest(sessionTmpToken.toByteArray(Charsets.UTF_8))
        val reversedToken = sessionTmpToken.reversed()
        val ivBytes = MessageDigest.getInstance("SHA-256").digest(reversedToken.toByteArray(Charsets.UTF_8))
        val cipherText = try { Base64.decode(encoded, Base64.DEFAULT) }
            catch (_: IllegalArgumentException) { throw IllegalStateException("Trường DHCP được đánh dấu mã hóa nhưng không phải Base64 hợp lệ") }
        val cipher = Cipher.getInstance("AES/CBC/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, javax.crypto.spec.SecretKeySpec(keyBytes, "AES"), javax.crypto.spec.IvParameterSpec(ivBytes.copyOf(16)))
        val plain = cipher.doFinal(cipherText)
        // CryptoJS ZeroPadding removes trailing zero bytes after AES-CBC decryption.
        var end = plain.size
        while (end > 0 && plain[end - 1].toInt() == 0) end--
        val decoded = String(plain, 0, end, Charsets.UTF_8).trim()
        val octets = decoded.split('.')
        val validIpv4 = octets.size == 4 && octets.all { part ->
            part.isNotEmpty() && part.all(Char::isDigit) && part.toIntOrNull()?.let { it in 0..255 } == true
        }
        if (!validIpv4) throw IllegalStateException("Giá trị DHCP F6601P giải mã không phải IPv4 hợp lệ")
        return decoded
    }

    private fun openF6601pLanPage(): String {
        val page = getText("/?_type=menuView&_tag=lanMgrIpv4&Menu3Location=0&_=${System.currentTimeMillis()}")
        if (page.isBlank()) throw IllegalStateException("Không mở được trang LAN của F6601P.")
        val encoded = Regex("""_sessionTmpToken\s*=\s*"((?:\\.|[^"\\])*)"""")
            .findAll(page).lastOrNull()?.groupValues?.getOrNull(1).orEmpty()
        val token = decodeJavascriptString(encoded)
        if (token.isBlank()) throw IllegalStateException("F6601P không cấp token thao tác LAN.")
        return token
    }

    /** F6601P VT9.3.10P2N7 only: read Local Network > DNS configuration. */
    fun readF6601pDnsConfiguration(): JSONObject {
        require(modelKey == RouterDefaults.F6601P) { "DNS Configuration chỉ hỗ trợ F6601P." }
        openF6601pDnsPage()
        val localXml = getXml("/?_type=menuData&_tag=dns_localdns_lua.lua&_=${System.currentTimeMillis()}")
        val dns = parseZteInstances(localXml, "OBJ_DNS_ID").firstOrNull().orEmpty()
        val hostXml = getXml("/?_type=menuData&_tag=dns_hostname_lua.lua&_=${System.currentTimeMillis()}")
        val hosts = JSONArray()
        for (row in parseZteInstances(hostXml, "ALLDNSHOST")) {
            hosts.put(JSONObject()
                .put("id", firstValue(row, "_InstID"))
                .put("hostName", firstValue(row, "HostName"))
                .put("ipAddress", firstValue(row, "IPAddress"))
                .put("leaseTime", firstValue(row, "LeaseTime"))
                .put("objId", firstValue(row, "OBJID")))
        }
        return JSONObject()
            .put("success", true)
            .put("domainName", firstValue(dns, "DomainName"))
            .put("ipv4Primary", firstValue(dns, "SerIPAddress1"))
            .put("ipv4Secondary", firstValue(dns, "SerIPAddress2"))
            .put("ipv6Primary", firstValue(dns, "SerIPv6Address1").takeUnless { it == "::" }.orEmpty())
            .put("ipv6Secondary", firstValue(dns, "SerIPv6Address2").takeUnless { it == "::" }.orEmpty())
            .put("hosts", hosts)
            .put("timestamp", System.currentTimeMillis())
            .put("model", "F6601P")
    }

    /** F6601P DNS actions use the page's one-time _sessionTmpToken and signed Check header. */
    fun applyF6601pDnsAction(action: String, payload: JSONObject): JSONObject {
        require(modelKey == RouterDefaults.F6601P) { "DNS Configuration chỉ hỗ trợ F6601P." }
        val pageToken = openF6601pDnsPage()
        val values = linkedMapOf<String, String>()
        val tag: String
        when (action) {
            "domain" -> {
                val domain = payload.optString("domainName").trim()
                require(domain.length <= 255 && domain.all { it.code in 32..126 }) { "Domain Name phải là ASCII và tối đa 255 ký tự." }
                tag = "dns_localdns_lua.lua"
                values.putAll(linkedMapOf(
                    "IF_ACTION" to "Apply", "_InstID" to "IGD", "DomainName" to domain,
                    "Btn_cancel_instCfgArea" to "", "Btn_apply_instCfgArea" to ""
                ))
            }
            "dnsServer" -> {
                val ip4a = payload.optString("ipv4Primary", "0.0.0.0").trim().ifBlank { "0.0.0.0" }
                val ip4b = payload.optString("ipv4Secondary", "0.0.0.0").trim().ifBlank { "0.0.0.0" }
                val ip6a = payload.optString("ipv6Primary").trim().ifBlank { "::" }
                val ip6b = payload.optString("ipv6Secondary").trim().ifBlank { "::" }
                require(validIpv4(ip4a) && validIpv4(ip4b)) { "Địa chỉ IPv4 DNS không hợp lệ." }
                require(validIpv6(ip6a) && validIpv6(ip6b)) { "Địa chỉ IPv6 DNS không hợp lệ." }
                tag = "dns_localdns_lua.lua"
                values.putAll(linkedMapOf(
                    "IF_ACTION" to "Apply", "_InstID" to "IGD",
                    "SerIPAddress1" to ip4a, "SerIPAddress2" to ip4b,
                    "SerIPv6Address1" to ip6a, "SerIPv6Address2" to ip6b,
                    "Btn_cancel_LocalDnsServer" to "", "Btn_apply_LocalDnsServer" to ""
                ))
            }
            "addHost" -> {
                val hostname = payload.optString("hostName").trim()
                val ip = payload.optString("ipAddress").trim()
                require(hostname.isNotEmpty() && hostname.length <= 255 && hostname.all { it.code in 32..126 }) {
                    "Host Name bắt buộc, chỉ dùng ASCII và tối đa 255 ký tự."
                }
                require(validIpv4(ip)) { "IP Address không hợp lệ." }
                tag = "dns_hostname_lua.lua"
                values.putAll(linkedMapOf(
                    "IF_ACTION" to "Apply", "_InstID" to "-1", "OBJID" to "DNS",
                    "LeaseTime" to "isDNSHOSTInst", "HostName" to hostname, "IPAddress" to ip
                ))
            }
            "updateHost" -> {
                val id = payload.optString("id").trim()
                val hostname = payload.optString("hostName").trim()
                val ip = payload.optString("ipAddress").trim()
                require(id.startsWith("IGD.")) { "Host Name ID không hợp lệ." }
                require(hostname.isNotEmpty() && hostname.length <= 255 && hostname.all { it.code in 32..126 }) {
                    "Host Name bắt buộc, chỉ dùng ASCII và tối đa 255 ký tự."
                }
                require(validIpv4(ip)) { "IP Address không hợp lệ." }
                tag = "dns_hostname_lua.lua"
                values.putAll(linkedMapOf(
                    "IF_ACTION" to "Apply", "_InstID" to id, "OBJID" to "DNS",
                    "LeaseTime" to "isDNSHOSTInst", "HostName" to hostname, "IPAddress" to ip
                ))
            }
            "deleteHost" -> {
                val id = payload.optString("id").trim()
                require(id.startsWith("IGD.")) { "Host Name ID không hợp lệ." }
                tag = "dns_hostname_lua.lua"
                values.putAll(linkedMapOf(
                    "IF_ACTION" to "Delete", "_InstID" to id, "OBJID" to "DNS",
                    "LeaseTime" to "isDNSHOSTInst",
                    "HostName" to payload.optString("hostName"),
                    "IPAddress" to payload.optString("ipAddress")
                ))
            }
            else -> throw IllegalArgumentException("Thao tác DNS không hợp lệ.")
        }
        values["_sessionTOKEN"] = pageToken
        val body = values.entries.joinToString("&") { (k, v) ->
            URLEncoder.encode(k, "UTF-8") + "=" + URLEncoder.encode(v, "UTF-8")
        }
        val response = request(
            "POST",
            "/?_type=menuData&_tag=$tag",
            body,
            mapOf("Accept" to "application/xml, text/xml, */*; q=0.01", "Check" to createZteCheckHeader(body))
        )
        validateZteApplyResponse(response, "DNS")
        // Read back persisted values after every successful write.
        return readF6601pDnsConfiguration().put("message", "Router đã xác nhận Apply và đã đọc lại cấu hình.")
    }

    private fun openF6601pDnsPage(): String {
        val page = getText("/?_type=menuView&_tag=dns&Menu3Location=0&_=${System.currentTimeMillis()}")
        if (page.isBlank()) throw IllegalStateException("Không mở được trang DNS của F6601P.")
        val encoded = Regex("""_sessionTmpToken\s*=\s*"((?:\\.|[^"\\])*)"""")
            .findAll(page).lastOrNull()?.groupValues?.getOrNull(1).orEmpty()
        val token = decodeJavascriptString(encoded)
        if (token.isBlank()) throw IllegalStateException("F6601P không cấp token thao tác DNS.")
        return token
    }

    private fun validateZteApplyResponse(xml: String, feature: String) {
        val success = Regex("""<IF_ERRORPARAM>\s*SUCC\s*</IF_ERRORPARAM>""", RegexOption.IGNORE_CASE).containsMatchIn(xml) &&
            Regex("""<IF_ERRORTYPE>\s*SUCC\s*</IF_ERRORTYPE>""", RegexOption.IGNORE_CASE).containsMatchIn(xml)
        if (!success) {
            val error = Regex("""<IF_ERRORSTR>\s*([^<]+)\s*</IF_ERRORSTR>""", RegexOption.IGNORE_CASE)
                .find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            throw IllegalStateException("$feature: Router không xác nhận Apply${if (error.isNotBlank()) " ($error)" else ""}.")
        }
    }

    private fun validIpv4(value: String): Boolean {
        val parts = value.split(".")
        return parts.size == 4 && parts.all { part -> val n = part.toIntOrNull(); part.isNotEmpty() && part.length <= 3 && n != null && n in 0..255 }
    }

    private fun validIpv6(value: String): Boolean =
        value == "::" || (value.contains(":") && value.length <= 39 &&
            value.matches(Regex("[0-9A-Fa-f:]+")) && runCatching { java.net.InetAddress.getByName(value) is java.net.Inet6Address }.getOrDefault(false))

    private fun localEncryptionLabel(row: Map<String, String>): String {
        val beacon = firstValue(row, "BeaconType")
        val auth = firstValue(row, "11iAuthMode", "WPAAuthMode", "WEPAuthMode", "WPA3AuthMode")
        val encryption = firstValue(row, "11iEncryptType", "WPAEncryptType", "WPA3EncryptType")
        val security = when (beacon) {
            "None" -> "No Security"
            "Basic" -> "WEP"
            "WPA" -> "WPA"
            "11i" -> "WPA2"
            "WPAand11i" -> "WPA/WPA2"
            "WPA3" -> "WPA3"
            "11iandWPA3" -> "WPA2-PSK/WPA3-SAE"
            else -> beacon.ifBlank { "Unknown" }
        }
        if (security == "No Security" || security == "Unknown") return security
        val authLabel = when (auth) {
            "PSKAuthentication" -> "PSK"
            "EAPAuthentication" -> "EAP"
            "SAEAuthentication" -> "SAE"
            "OWEAuthentication" -> "OWE"
            "OpenSystem" -> "OpenSystem"
            "SharedAuthentication" -> "ShareKey"
            else -> ""
        }
        val encryptionLabel = when (encryption) {
            "AESEncryption" -> "AES"
            "TKIPEncryption" -> "TKIP"
            "TKIPandAESEncryption" -> "TKIP/AES"
            else -> ""
        }
        return listOf(security, authLabel, encryptionLabel).filter { it.isNotBlank() }.joinToString("-")
    }

}
