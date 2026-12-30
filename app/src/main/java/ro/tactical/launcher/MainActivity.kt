package ro.tactical.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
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
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var tvClock: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvBattery: TextView
    private lateinit var tvStatus: TextView
    private lateinit var compassDial: TacticalCompassView
    private lateinit var btnFlashlight: HazardButtonView
    private lateinit var adapter: AppAdapter

    private var allApps: List<AppEntry> = emptyList()
    private var torchOn = false
    private var torchCameraId: String? = null

    private lateinit var sensorManager: SensorManager
    private var rotationSensor: Sensor? = null
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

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
            if (level >= 0 && scale > 0) {
                val pct = (level * 100) / scale
                tvBattery.text = "BAT $pct%"
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvClock = findViewById(R.id.tvClock)
        tvDate = findViewById(R.id.tvDate)
        tvBattery = findViewById(R.id.tvBattery)
        tvStatus = findViewById(R.id.tvStatus)
        compassDial = findViewById(R.id.compassDial)
        btnFlashlight = findViewById(R.id.btnFlashlight)

        val rvApps: RecyclerView = findViewById(R.id.rvApps)
        rvApps.layoutManager = GridLayoutManager(this, 4)
        adapter = AppAdapter { app ->
            val launch = packageManager.getLaunchIntentForPackage(app.packageName)
            if (launch != null) {
                startActivity(launch)
            } else {
                Toast.makeText(this, "Nu pot deschide ${app.label}", Toast.LENGTH_SHORT).show()
            }
        }
        rvApps.adapter = adapter

        val etSearch: EditText = findViewById(R.id.etSearch)
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                filterApps(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        findViewById<TextView>(R.id.btnPhone).setOnClickListener {
            startActivity(Intent(Intent.ACTION_DIAL))
        }

        findViewById<TextView>(R.id.btnCamera).setOnClickListener {
            startActivity(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
        }

        setupTorch()
        btnFlashlight.setOnClickListener { toggleTorch() }

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

        loadApps()
        updateClock()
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

    override fun onBackPressed() {
        // Launcher stays on home screen when pressing back
    }

    private fun updateClock() {
        val now = Date()
        tvClock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        tvDate.text = SimpleDateFormat("EEE dd MMM yyyy", Locale("ro", "RO"))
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
            val deg = ((Math.toDegrees(orientationAngles[0].toDouble()) + 360.0) % 360.0).toFloat()
            compassDial.headingDeg = deg
            tvStatus.text = "SYS: READY // HDG: ${deg.toInt().toString().padStart(3, '0')}°"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
