package app.maket

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import app.maket.data.AppLifecycle
import app.maket.platform.AndroidBridge
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var pendingPick: CompletableDeferred<Uri?>? = null
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val picker = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        pendingPick?.complete(uri)
        pendingPick = null
    }

    private var pendingDoc: CompletableDeferred<Uri?>? = null
    private val docPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        pendingDoc?.complete(uri)
        pendingDoc = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AndroidBridge.appContext = applicationContext
        AndroidBridge.view = window.decorView
        AndroidBridge.launchPicker = { deferred ->
            pendingPick?.complete(null)
            pendingPick = deferred
            try {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            } catch (e: Exception) {
                deferred.complete(null)
                pendingPick = null
            }
        }
        AndroidBridge.launchDocPicker = { types, deferred ->
            pendingDoc?.complete(null)
            pendingDoc = deferred
            try {
                docPicker.launch(types.toTypedArray())
            } catch (e: Exception) {
                deferred.complete(null)
                pendingDoc = null
            }
        }
        setContent { App() }
    }

    override fun onStop() {
        super.onStop()
        ioScope.launch { AppLifecycle.flush() }
    }

    override fun onDestroy() {
        if (AndroidBridge.launchPicker != null && isFinishing) AndroidBridge.launchPicker = null
        super.onDestroy()
    }
}
