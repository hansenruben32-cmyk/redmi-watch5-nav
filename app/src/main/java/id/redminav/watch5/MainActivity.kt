package id.redminav.watch5

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : AppCompatActivity() {

    private lateinit var switchBridge: MaterialSwitch
    private lateinit var tvStatusBadge: TextView
    private lateinit var tvStep1Status: TextView
    private lateinit var tvStep2Status: TextView
    private lateinit var btnGrantListener: Button
    private lateinit var btnGrantPostNotif: Button
    private lateinit var btnOpenMiFitness: Button
    private lateinit var btnSendTest: Button
    private lateinit var chipGroupPreset: ChipGroup
    private lateinit var chipHemat: Chip
    private lateinit var chipNormal: Chip
    private lateinit var chipDetail: Chip
    private lateinit var switchEta: MaterialSwitch
    private lateinit var tvPreviewTitle: TextView
    private lateinit var tvPreviewBody: TextView
    private lateinit var tvHistory: TextView

    private val postNotifLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissionUi()
        if (granted) {
            WatchNotifier.ensureChannel(this)
            Toast.makeText(this, "Izin notifikasi aktif!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        WatchNotifier.ensureChannel(this)

        bindViews()
        setupControls()
        renderSnapshot(BridgeState.current())
    }

    override fun onResume() {
        super.onResume()
        refreshPermissionUi()
        BridgeState.onStateChanged = { snap ->
            runOnUiThread { renderSnapshot(snap) }
        }
        renderSnapshot(BridgeState.current())
    }

    override fun onPause() {
        super.onPause()
        BridgeState.onStateChanged = null
    }

    private fun bindViews() {
        switchBridge = findViewById(R.id.switchBridge)
        tvStatusBadge = findViewById(R.id.tvStatusBadge)
        tvStep1Status = findViewById(R.id.tvStep1Status)
        tvStep2Status = findViewById(R.id.tvStep2Status)
        btnGrantListener = findViewById(R.id.btnGrantListener)
        btnGrantPostNotif = findViewById(R.id.btnGrantPostNotif)
        btnOpenMiFitness = findViewById(R.id.btnOpenMiFitness)
        btnSendTest = findViewById(R.id.btnSendTest)
        chipGroupPreset = findViewById(R.id.chipGroupPreset)
        chipHemat = findViewById(R.id.chipHemat)
        chipNormal = findViewById(R.id.chipNormal)
        chipDetail = findViewById(R.id.chipDetail)
        switchEta = findViewById(R.id.switchEta)
        tvPreviewTitle = findViewById(R.id.tvPreviewTitle)
        tvPreviewBody = findViewById(R.id.tvPreviewBody)
        tvHistory = findViewById(R.id.tvHistory)
    }

    private fun setupControls() {
        switchBridge.isChecked = BridgePrefs.isEnabled(this)
        switchBridge.setOnCheckedChangeListener { _, checked ->
            BridgePrefs.setEnabled(this, checked)
            refreshPermissionUi()
        }

        switchEta.isChecked = BridgePrefs.showEta(this)
        switchEta.setOnCheckedChangeListener { _, checked ->
            BridgePrefs.setShowEta(this, checked)
        }

        when (BridgePrefs.getPreset(this)) {
            AlertPreset.HEMAT -> chipHemat.isChecked = true
            AlertPreset.NORMAL -> chipNormal.isChecked = true
            AlertPreset.DETAIL -> chipDetail.isChecked = true
        }

        chipGroupPreset.setOnCheckedStateChangeListener { _, checkedIds ->
            val preset = when (checkedIds.firstOrNull()) {
                R.id.chipHemat -> AlertPreset.HEMAT
                R.id.chipDetail -> AlertPreset.DETAIL
                else -> AlertPreset.NORMAL
            }
            BridgePrefs.setPreset(this, preset)
        }

        btnGrantListener.setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        btnGrantPostNotif.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                Toast.makeText(this, "Sudah aktif otomatis di Android ini", Toast.LENGTH_SHORT).show()
            }
        }

        btnOpenMiFitness.setOnClickListener {
            val launch = packageManager.getLaunchIntentForPackage("com.xiaomi.wearable")
            if (launch != null) {
                startActivity(launch)
            } else {
                Toast.makeText(
                    this,
                    "Buka Mi Fitness → Perangkat → Notifikasi Aplikasi → aktifkan RedmiNav",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        btnSendTest.setOnClickListener {
            if (!WatchNotifier.hasPostPermission(this)) {
                Toast.makeText(this, "Aktifkan dulu Izin Kirim Notifikasi (Langkah 2)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            WatchNotifier.sendTestAlert(this)
            Toast.makeText(this, "Notifikasi tes dikirim! Cek layar Redmi Watch 5 Active.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshPermissionUi() {
        val listenerOk = isNotificationListenerEnabled()
        val postOk = WatchNotifier.hasPostPermission(this)
        val enabled = BridgePrefs.isEnabled(this)

        tvStep1Status.text = if (listenerOk) "✅ Aktif" else "⚠️ Belum aktif"
        btnGrantListener.text = if (listenerOk) "Pengaturan" else "Aktifkan"

        tvStep2Status.text = if (postOk) "✅ Aktif" else "⚠️ Belum aktif"
        btnGrantPostNotif.isEnabled = !postOk
        btnGrantPostNotif.text = if (postOk) "Sudah Aktif" else "Izinkan"

        tvStatusBadge.text = when {
            !enabled -> "NONAKTIF"
            listenerOk && postOk -> "SIAP • MENUNGGU MAPS"
            else -> "PERLU IZIN"
        }
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val target = ComponentName(this, MapsBridgeService::class.java).flattenToString()
        return flat.split(':').any { it.equals(target, ignoreCase = true) }
    }

    private fun renderSnapshot(snap: WatchPreviewSnapshot) {
        tvPreviewTitle.text = snap.title
        tvPreviewBody.text = snap.body
        tvHistory.text = if (snap.history.isEmpty()) {
            "Belum ada riwayat belokan."
        } else {
            snap.history.joinToString("\n")
        }
    }
}
