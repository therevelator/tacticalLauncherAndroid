package ro.tactical.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.view.HapticFeedbackConstants
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var ivWallpaper: ImageView
    private lateinit var btnWallSwitch: TextView
    private lateinit var btnTintToggle: TextView
    private lateinit var clockPanel: TacticalClockPanelView
    private lateinit var compassDial: TacticalCompassView
    private lateinit var btnPhone: TacticalHardwareButtonView
    private lateinit var btnCamera: TacticalHardwareButtonView
    private lateinit var btnFlashlight: HazardButtonView
    private lateinit var adapter: AppAdapter

    private val wallpapers = listOf(
        "ARMOR" to R.drawable.bg_armor_plate,
        "TOPO" to R.drawable.bg_tactical_topo
    )
    private var wallIndex = 0
    private var oliveTint = true

    private var allApps: List<AppEntry> = emptyList()
    private var torchOn = false
    private var torchCameraId: String? = null

    private lateinit var sensorManager: SensorManager
    private var rotationSensor: Sensor? = null
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var smoothedHeading = 0f

    private val handler = Handler(Looper.getMainLooper())
    private val clockTick = object : Runnable {
        override fun run() {
            updateClock()
            handler.postDelayed(this, 1000L)
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            if (level >= 0 && scale > 0) {
                clockPanel.batteryPct = (level * 100) / scale
                clockPanel.isCharging = charging
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val prefs = getSharedPreferences("tactical_prefs", Context.MODE_PRIVATE)
        wallIndex = prefs.getInt("wall_index", 0).coerceIn(0, wallpapers.lastIndex)
        oliveTint = prefs.getBoolean("olive_tint", true)

        ivWallpaper = findViewById(R.id.ivWallpaper)
        btnWallSwitch = findViewById(R.id.btnWallSwitch)
        btnTintToggle = findViewById(R.id.btnTintToggle)
        clockPanel = findViewById(R.id.clockPanel)
        compassDial = findViewById(R.id.compassDial)
        btnPhone = findViewById(R.id.btnPhone)
        btnCamera = findViewById(R.id.btnCamera)
        btnFlashlight = findViewById(R.id.btnFlashlight)

        btnPhone.label = getString(R.string.phone)
        btnPhone.ledColor = Color.parseColor("#86D68C")
        btnCamera.label = getString(R.string.camera)
        btnCamera.ledColor = Color.parseColor("#ECC25A")

        val rvApps: RecyclerView = findViewById(R.id.rvApps)
        rvApps.layoutManager = GridLayoutManager(this, 4)
        adapter = AppAdapter { app ->
            rvApps.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            val launch = packageManager.getLaunchIntentForPackage(app.packageName)
            if (launch != null) {
                startActivity(launch)
            } else {
                Toast.makeText(this, "Nu pot deschide ${app.label}", Toast.LENGTH_SHORT).show()
            }
        }
        adapter.oliveTintEnabled = oliveTint
        rvApps.adapter = adapter

        applyWallpaper()
        applyTintLabel()

        btnWallSwitch.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            wallIndex = (wallIndex + 1) % wallpapers.size
            prefs.edit().putInt("wall_index", wallIndex).apply()
            applyWallpaper()
        }

        btnTintToggle.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            oliveTint = !oliveTint
            prefs.edit().putBoolean("olive_tint", oliveTint).apply()
            adapter.oliveTintEnabled = oliveTint
            applyTintLabel()
        }

        val etSearch: EditText = findViewById(R.id.etSearch)
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterApps(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnPhone.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            startActivity(Intent(Intent.ACTION_DIAL))
        }

        btnCamera.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
        }

        setupTorch()
        btnFlashlight.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            toggleTorch()
        }

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        loadApps()
        updateClock()
    }

    private fun applyWallpaper() {
        val (name, resId) = wallpapers[wallIndex]
        ivWallpaper.setImageResource(resId)
        btnWallSwitch.text = "WALL: $name"
    }

    private fun applyTintLabel() {
        btnTintToggle.text = if (oliveTint) "HUD: ON" else "HUD: OFF"
        btnTintToggle.setTextColor(
            Color.parseColor(if (oliveTint) "#86D68C" else "#B9B99C")
        )
    }

    override fun onResume() {
        super.onResume()
        handler.post(clockTick)
        registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(clockTick)
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {
        }
        sensorManager.unregisterListener(this)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // Launcher stays on home screen
    }

    private fun updateClock() {
        val now = Date()
        clockPanel.timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        clockPanel.secondsText = SimpleDateFormat("ss", Locale.getDefault()).format(now)
        clockPanel.dateText = SimpleDateFormat("EEE dd MMM yyyy", Locale("ro", "RO"))
            .format(now)
            .uppercase(Locale.getDefault())
    }

    private fun loadApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(intent, 0)
        allApps = resolved
            .filter { it.activityInfo.packageName != packageName }
            .map {
                AppEntry(
                    label = it.loadLabel(pm).toString(),
                    packageName = it.activityInfo.packageName,
                    icon = it.loadIcon(pm)
                )
            }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
        adapter.submit(allApps)
    }

    private fun filterApps(query: String) {
        val q = query.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) {
            adapter.submit(allApps)
        } else {
            adapter.submit(allApps.filter { it.label.lowercase(Locale.getDefault()).contains(q) })
        }
    }

    private fun setupTorch() {
        val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        try {
            torchCameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            torchCameraId = null
        }
    }

    private fun toggleTorch() {
        val id = torchCameraId ?: run {
            Toast.makeText(this, "Lanternă indisponibilă", Toast.LENGTH_SHORT).show()
            return
        }
        val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
        try {
            torchOn = !torchOn
            cm.setTorchMode(id, torchOn)
            btnFlashlight.active = torchOn
        } catch (_: Exception) {
            torchOn = false
            btnFlashlight.active = false
        }
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val target = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()
            // Fluid-damped angular interpolation
            var delta = target - smoothedHeading
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            smoothedHeading = (smoothedHeading + delta * 0.2f + 360f) % 360f
            compassDial.headingDeg = smoothedHeading
            clockPanel.headingDeg = smoothedHeading.toInt()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
