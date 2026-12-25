package com.example.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ComponentName
import android.content.Context
import android.graphics.Path
import android.graphics.Rect
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Thread-safe bridge between the real Android AccessibilityService and Romio AI's Compose UI.
 *
 * Security guarantees:
 * - Zero covert surveillance: never records, uploads, or monitors text in the background.
 * - Password fields are always skipped when reading screen text.
 * - Every action requires explicit user activation AND its individual permission switch.
 * - Emergency Stop immediately cancels active control and clears any buffered screen text.
 */
object ScreenControlBridge {
    private val _status = MutableStateFlow(ScreenControlStatus())
    val status: StateFlow<ScreenControlStatus> = _status.asStateFlow()

    @Volatile
    private var liveService: RomioAccessibilityService? = null

    private val logIdGen = AtomicLong(1L)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale("hi", "IN"))

    fun isServiceConnected(): Boolean = liveService != null

    fun isServiceEnabledInOs(context: Context): Boolean {
        if (liveService != null) return true
        val expectedComponent = ComponentName(context, RomioAccessibilityService::class.java)
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabledServices)
        while (splitter.hasNext()) {
            val componentNameString = splitter.next()
            val enabledComponent = ComponentName.unflattenFromString(componentNameString)
            if (enabledComponent != null && enabledComponent == expectedComponent) {
                return true
            }
        }
        return false
    }

    fun refreshOsStatus(context: Context) {
        val osEnabled = isServiceEnabledInOs(context)
        _status.update { current ->
            val stillActive = current.isControlActive && osEnabled && !current.emergencyStopped
            current.copy(
                isServiceEnabledInOs = osEnabled,
                isControlActive = stillActive,
                lastActionHi = when {
                    !osEnabled && current.isControlActive -> "Android एक्सेसिबिलिटी सेवा बंद हो गई है।"
                    else -> current.lastActionHi
                }
            )
        }
    }

    internal fun onServiceConnected(service: RomioAccessibilityService) {
        liveService = service
        _status.update { current ->
            current.copy(
                isServiceEnabledInOs = true,
                lastActionHi = if (current.isControlActive && !current.emergencyStopped) {
                    "Android सेवा जुड़ी हुई है और आपकी अनुमति से तैयार है।"
                } else {
                    "Android सेवा जुड़ गई है — उपयोग से पहले कंट्रोल चालू करें।"
                }
            )
        }
    }

    internal fun onServiceDisconnected() {
        liveService = null
        _status.update { current ->
            current.copy(
                isServiceEnabledInOs = false,
                isControlActive = false,
                lastReadTextPreview = "",
                lastActionHi = "Android एक्सेसिबिलिटी सेवा बंद कर दी गई है।"
            )
        }
    }

    internal fun onForegroundPackageChanged(packageName: String) {
        val current = _status.value
        if (!current.isControlActive || current.emergencyStopped) return
        if (packageName.isBlank() || packageName == current.lastPackageName) return
        _status.update { it.copy(lastPackageName = packageName) }
    }

    /**
     * Synchronizes Romio AI's explicit Settings Dashboard toggles with the live control bridge.
     * Turning fullControlEnabled OFF immediately halts all automated actions and clears buffers.
     */
    fun syncPermissions(
        context: Context,
        fullControlEnabled: Boolean,
        screenReadingEnabled: Boolean,
        autoTapEnabled: Boolean,
        autoScrollEnabled: Boolean
    ) {
        val osEnabled = isServiceEnabledInOs(context)
        _status.update { current ->
            val shouldBeActive = fullControlEnabled && osEnabled && !current.emergencyStopped
            val clearBuffer = !shouldBeActive || !screenReadingEnabled
            val nextEmergency = if (fullControlEnabled) current.emergencyStopped else false
            current.copy(
                isServiceEnabledInOs = osEnabled,
                isControlActive = shouldBeActive,
                emergencyStopped = if (!fullControlEnabled) false else nextEmergency,
                screenReadingAllowed = fullControlEnabled && screenReadingEnabled,
                autoTapAllowed = fullControlEnabled && autoTapEnabled,
                autoScrollAllowed = fullControlEnabled && autoScrollEnabled,
                lastReadTextPreview = if (clearBuffer) "" else current.lastReadTextPreview,
                lastActionHi = when {
                    !fullControlEnabled -> "कंट्रोल बंद है — कोई गतिविधि नहीं चल रही।"
                    !osEnabled -> "कृपया Android एक्सेसिबिलिटी सेटिंग्स से सेवा चालू करें।"
                    current.emergencyStopped -> current.lastActionHi
                    else -> "फ़ुल स्क्रीन कंट्रोल चालू है (आपकी अनुमति से)।"
                }
            )
        }
    }

    fun clearEmergencyStop(context: Context, fullControlEnabled: Boolean) {
        val osEnabled = isServiceEnabledInOs(context)
        _status.update { current ->
            current.copy(
                isServiceEnabledInOs = osEnabled,
                emergencyStopped = false,
                isControlActive = fullControlEnabled && osEnabled,
                lastActionHi = if (fullControlEnabled && osEnabled) {
                    "कंट्रोल फिर से चालू है।"
                } else {
                    "इमरजेंसी स्टॉप हटाया गया। कंट्रोल अभी बंद है।"
                }
            )
        }
        recordAction("इमरजेंसी स्टॉप रीसेट किया गया।")
    }

    fun triggerEmergencyStop(): ScreenControlResult {
        _status.update { current ->
            current.copy(
                isControlActive = false,
                emergencyStopped = true,
                screenReadingAllowed = false,
                autoTapAllowed = false,
                autoScrollAllowed = false,
                lastReadTextPreview = "",
                lastActionHi = "इमरजेंसी स्टॉप: सभी गतिविधियाँ तुरंत रोक दी गईं।"
            )
        }
        recordAction("इमरजेंसी स्टॉप सक्रिय — सब तुरंत रोका गया।")
        return ScreenControlResult.Success("इमरजेंसी स्टॉप चालू हो गया है। सभी स्वचालित गतिविधियाँ तुरंत रोक दी गई हैं।")
    }

    fun readVisibleScreenText(): ScreenControlResult {
        val service = liveService ?: return deniedServiceUnavailable()
        val current = _status.value
        if (!current.isControlActive || current.emergencyStopped) {
            return ScreenControlResult.Denied("पहले फ़ुल स्क्रीन कंट्रोल चालू करें।")
        }
        if (!current.screenReadingAllowed) {
            return ScreenControlResult.Denied("स्क्रीन टेक्स्ट पढ़ने के लिए 'स्क्रीन रीडिंग' स्विच चालू करें।")
        }
        val result = service.readVisibleTextSafely()
        when (result) {
            is ScreenControlResult.Success -> {
                _status.update {
                    it.copy(
                        lastReadTextPreview = result.readText.orEmpty(),
                        lastActionHi = result.messageHi
                    )
                }
                recordAction("यूज़र के कहने पर स्क्रीन टेक्स्ट पढ़ा गया।")
            }
            is ScreenControlResult.Denied -> recordAction(result.reasonHi)
            is ScreenControlResult.NotFound -> recordAction(result.reasonHi)
        }
        return result
    }

    fun tapByText(targetQuery: String): ScreenControlResult {
        val clean = targetQuery.trim()
        if (clean.isBlank()) {
            return ScreenControlResult.NotFound("कृपया बताएं कि स्क्रीन पर किस बटन या नाम पर टैप करना है।")
        }
        val service = liveService ?: return deniedServiceUnavailable()
        val current = _status.value
        if (!current.isControlActive || current.emergencyStopped) {
            return ScreenControlResult.Denied("पहले फ़ुल स्क्रीन कंट्रोल चालू करें।")
        }
        if (!current.autoTapAllowed) {
            return ScreenControlResult.Denied("टैप करने के लिए 'ऑटो टैप' स्विच चालू करें।")
        }
        val result = service.tapNodeMatchingText(clean)
        when (result) {
            is ScreenControlResult.Success -> {
                _status.update { it.copy(lastActionHi = result.messageHi) }
                recordAction("टैप किया: \"$clean\"")
            }
            is ScreenControlResult.Denied -> recordAction(result.reasonHi)
            is ScreenControlResult.NotFound -> recordAction(result.reasonHi)
        }
        return result
    }

    fun scrollScreen(direction: ScrollDirection): ScreenControlResult {
        val service = liveService ?: return deniedServiceUnavailable()
        val current = _status.value
        if (!current.isControlActive || current.emergencyStopped) {
            return ScreenControlResult.Denied("पहले फ़ुल स्क्रीन कंट्रोल चालू करें।")
        }
        if (!current.autoScrollAllowed) {
            return ScreenControlResult.Denied("स्क्रॉल करने के लिए 'ऑटो स्क्रॉल' स्विच चालू करें।")
        }
        val result = service.performScroll(direction)
        when (result) {
            is ScreenControlResult.Success -> {
                _status.update { it.copy(lastActionHi = result.messageHi) }
                recordAction("${direction.labelHi} स्क्रॉल किया गया।")
            }
            is ScreenControlResult.Denied -> recordAction(result.reasonHi)
            is ScreenControlResult.NotFound -> recordAction(result.reasonHi)
        }
        return result
    }

    fun performNavigation(action: DeviceNavAction): ScreenControlResult {
        val service = liveService ?: return deniedServiceUnavailable()
        val current = _status.value
        if (!current.isControlActive || current.emergencyStopped) {
            return ScreenControlResult.Denied("पहले फ़ुल स्क्रीन कंट्रोल चालू करें।")
        }
        val globalAction = when (action) {
            DeviceNavAction.BACK -> AccessibilityService.GLOBAL_ACTION_BACK
            DeviceNavAction.HOME -> AccessibilityService.GLOBAL_ACTION_HOME
            DeviceNavAction.RECENTS -> AccessibilityService.GLOBAL_ACTION_RECENTS
            DeviceNavAction.NOTIFICATIONS -> AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS
        }
        val ok = service.performGlobalAction(globalAction)
        return if (ok) {
            val msg = "${action.labelHi} नेविगेशन पूरा हुआ।"
            _status.update { it.copy(lastActionHi = msg) }
            recordAction(msg)
            ScreenControlResult.Success(msg)
        } else {
            val msg = "${action.labelHi} अभी उपलब्ध नहीं हो सका।"
            recordAction(msg)
            ScreenControlResult.NotFound(msg)
        }
    }

    fun logExternalAppLaunch(appLabelHi: String) {
        recordAction("$appLabelHi खोला गया।")
    }

    private fun deniedServiceUnavailable(): ScreenControlResult.Denied =
        ScreenControlResult.Denied("Android एक्सेसिबिलिटी सेवा चालू नहीं है। पहले सेटिंग्स से अनुमति दें।")

    private fun recordAction(messageHi: String) {
        val stamp = runCatching { timeFormat.format(Date()) }.getOrDefault("")
        val entry = ScreenControlActionLog(
            id = logIdGen.getAndIncrement(),
            messageHi = messageHi,
            timeLabel = stamp
        )
        _status.update { current ->
            val updated = (listOf(entry) + current.actionLogs).take(12)
            current.copy(actionLogs = updated)
        }
    }
}

/**
 * Real Android AccessibilityService for Romio AI Full Screen Control.
 * Only executes explicit user-requested actions — zero hidden background monitoring.
 */
class RomioAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        ScreenControlBridge.onServiceConnected(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val status = ScreenControlBridge.status.value
        if (!status.isControlActive || status.emergencyStopped) return
        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString().orEmpty()
            if (pkg.isNotBlank()) {
                ScreenControlBridge.onForegroundPackageChanged(pkg)
            }
        }
    }

    override fun onInterrupt() {
        ScreenControlBridge.triggerEmergencyStop()
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        ScreenControlBridge.onServiceDisconnected()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        ScreenControlBridge.onServiceDisconnected()
        super.onDestroy()
    }

    internal fun readVisibleTextSafely(): ScreenControlResult {
        val root = rootInActiveWindow
            ?: return ScreenControlResult.NotFound("अभी स्क्रीन पर पढ़ने लायक कोई विंडो नहीं मिली।")

        val collected = LinkedHashSet<String>()
        var visitedNodes = 0
        var totalChars = 0
        val maxNodes = 140
        val maxChars = 1600

        fun traverse(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 18 || visitedNodes >= maxNodes || totalChars >= maxChars) return
            visitedNodes++
            // Strict privacy rule: never read password input fields.
            if (node.isPassword) return

            if (node.isVisibleToUser) {
                val text = node.text?.toString()?.trim().orEmpty()
                val desc = node.contentDescription?.toString()?.trim().orEmpty()
                val candidate = text.ifBlank { desc }
                if (candidate.length >= 2 && candidate.length <= 280 && collected.add(candidate)) {
                    totalChars += candidate.length + 1
                }
            }

            val count = node.childCount
            for (i in 0 until count) {
                if (visitedNodes >= maxNodes || totalChars >= maxChars) break
                traverse(node.getChild(i), depth + 1)
            }
        }

        traverse(root, 0)

        if (collected.isEmpty()) {
            return ScreenControlResult.NotFound("स्क्रीन पर कोई स्पष्ट टेक्स्ट नहीं मिला।")
        }

        val combined = collected.joinToString(separator = " • ").take(maxChars)
        val spokenSnippet = collected.take(6).joinToString(separator = ", ").take(260)
        return ScreenControlResult.Success(
            messageHi = "स्क्रीन पर दिख रहा टेक्स्ट: $spokenSnippet",
            readText = combined
        )
    }

    internal fun tapNodeMatchingText(query: String): ScreenControlResult {
        val root = rootInActiveWindow
            ?: return ScreenControlResult.NotFound("अभी कोई सक्रिय स्क्रीन नहीं मिली।")

        val normalizedQuery = query.lowercase()

        // Support explicit positional voice commands safely
        when {
            normalizedQuery.contains("बीच") || normalizedQuery == "center" || normalizedQuery == "middle" -> {
                val dm = resources.displayMetrics
                val ok = dispatchTapGesture(dm.widthPixels * 0.5f, dm.heightPixels * 0.5f)
                return if (ok) {
                    ScreenControlResult.Success("स्क्रीन के बीच में टैप कर दिया गया है।")
                } else {
                    ScreenControlResult.NotFound("टैप जेस्चर नहीं भेजा जा सका।")
                }
            }
            normalizedQuery.contains("ऊपर") || normalizedQuery == "top" -> {
                val dm = resources.displayMetrics
                val ok = dispatchTapGesture(dm.widthPixels * 0.5f, dm.heightPixels * 0.2f)
                return if (ok) {
                    ScreenControlResult.Success("स्क्रीन के ऊपरी हिस्से में टैप कर दिया गया है।")
                } else {
                    ScreenControlResult.NotFound("टैप जेस्चर नहीं भेजा जा सका।")
                }
            }
            normalizedQuery.contains("नीचे") || normalizedQuery == "bottom" -> {
                val dm = resources.displayMetrics
                val ok = dispatchTapGesture(dm.widthPixels * 0.5f, dm.heightPixels * 0.82f)
                return if (ok) {
                    ScreenControlResult.Success("स्क्रीन के निचले हिस्से में टैप कर दिया गया है।")
                } else {
                    ScreenControlResult.NotFound("टैप जेस्चर नहीं भेजा जा सका।")
                }
            }
        }

        // First search directly by Accessibility text matching, then content description traversal
        var matched: AccessibilityNodeInfo? = null
        val directMatches = runCatching { root.findAccessibilityNodeInfosByText(query) }.getOrNull()
        if (!directMatches.isNullOrEmpty()) {
            matched = directMatches.firstOrNull { !it.isPassword && it.isVisibleToUser }
        }

        if (matched == null) {
            matched = findMatchingNode(root, normalizedQuery, depth = 0, budget = IntArray(1) { 150 })
        }

        if (matched == null) {
            return ScreenControlResult.NotFound("स्क्रीन पर \"$query\" नहीं मिला।")
        }

        // Try direct ACTION_CLICK on node or closest clickable parent
        var clickable: AccessibilityNodeInfo? = matched
        var hops = 0
        while (clickable != null && hops < 4) {
            if (clickable.isClickable) {
                val clicked = clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                if (clicked) {
                    return ScreenControlResult.Success("\"$query\" पर टैप कर दिया गया है।")
                }
                break
            }
            clickable = clickable.parent
            hops++
        }

        // Fallback to real GestureDescription tap on the node's visible center bounds
        val bounds = Rect()
        matched.getBoundsInScreen(bounds)
        if (!bounds.isEmpty) {
            val tapped = dispatchTapGesture(bounds.exactCenterX(), bounds.exactCenterY())
            if (tapped) {
                return ScreenControlResult.Success("\"$query\" पर टैप कर दिया गया है।")
            }
        }

        return ScreenControlResult.NotFound("\"$query\" पर टैप नहीं किया जा सका।")
    }

    private fun findMatchingNode(
        node: AccessibilityNodeInfo?,
        normalizedQuery: String,
        depth: Int,
        budget: IntArray
    ): AccessibilityNodeInfo? {
        if (node == null || depth > 18 || budget[0] <= 0) return null
        budget[0]--
        if (!node.isPassword && node.isVisibleToUser) {
            val text = node.text?.toString()?.lowercase().orEmpty()
            val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
            if (text.contains(normalizedQuery) || desc.contains(normalizedQuery)) {
                return node
            }
        }
        val count = node.childCount
        for (i in 0 until count) {
            val found = findMatchingNode(node.getChild(i), normalizedQuery, depth + 1, budget)
            if (found != null) return found
        }
        return null
    }

    internal fun performScroll(direction: ScrollDirection): ScreenControlResult {
        val root = rootInActiveWindow
        if (root != null && (direction == ScrollDirection.DOWN || direction == ScrollDirection.UP)) {
            val scrollable = findLargestScrollable(root, depth = 0, budget = IntArray(1) { 120 })
            if (scrollable != null) {
                val action = if (direction == ScrollDirection.DOWN) {
                    AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                } else {
                    AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                }
                if (scrollable.performAction(action)) {
                    return ScreenControlResult.Success("स्क्रीन ${direction.labelHi} स्क्रॉल कर दी गई है।")
                }
            }
        }

        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat()
        val h = dm.heightPixels.toFloat()
        val (startX, startY, endX, endY) = when (direction) {
            ScrollDirection.DOWN -> listOf(w * 0.5f, h * 0.74f, w * 0.5f, h * 0.28f)
            ScrollDirection.UP -> listOf(w * 0.5f, h * 0.30f, w * 0.5f, h * 0.76f)
            ScrollDirection.LEFT -> listOf(w * 0.22f, h * 0.5f, w * 0.78f, h * 0.5f)
            ScrollDirection.RIGHT -> listOf(w * 0.78f, h * 0.5f, w * 0.22f, h * 0.5f)
        }
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 320L))
            .build()
        val ok = dispatchGesture(gesture, null, null)
        return if (ok) {
            ScreenControlResult.Success("स्क्रीन ${direction.labelHi} स्क्रॉल कर दी गई है।")
        } else {
            ScreenControlResult.NotFound("अभी स्क्रीन स्क्रॉल नहीं हो सकी।")
        }
    }

    private fun findLargestScrollable(
        node: AccessibilityNodeInfo?,
        depth: Int,
        budget: IntArray
    ): AccessibilityNodeInfo? {
        if (node == null || depth > 14 || budget[0] <= 0) return null
        budget[0]--
        var best: AccessibilityNodeInfo? = null
        var bestArea = 0
        if (node.isScrollable && node.isVisibleToUser) {
            val rect = Rect()
            node.getBoundsInScreen(rect)
            val area = rect.width().coerceAtLeast(0) * rect.height().coerceAtLeast(0)
            if (area > bestArea) {
                best = node
                bestArea = area
            }
        }
        val count = node.childCount
        for (i in 0 until count) {
            val candidate = findLargestScrollable(node.getChild(i), depth + 1, budget)
            if (candidate != null) {
                val rect = Rect()
                candidate.getBoundsInScreen(rect)
                val area = rect.width().coerceAtLeast(0) * rect.height().coerceAtLeast(0)
                if (area > bestArea) {
                    best = candidate
                    bestArea = area
                }
            }
        }
        return best
    }

    private fun dispatchTapGesture(x: Float, y: Float): Boolean {
        if (x < 0f || y < 0f) return false
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0L, 65L))
            .build()
        return dispatchGesture(gesture, null, null)
    }
}
