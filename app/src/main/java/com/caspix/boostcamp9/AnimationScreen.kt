package com.caspix.boostcamp9

import android.graphics.Color
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.airbnb.lottie.LottieAnimationView
import java.util.Locale
import kotlin.math.sqrt

class AnimationScreen : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var proxSensor: Sensor? = null
    private var lightSensor: Sensor? = null
    private var accelSensor: Sensor? = null

    private lateinit var layout: ConstraintLayout
    private lateinit var textToSpeech: TextToSpeech
    private lateinit var statusText: TextView
    private lateinit var lottieEye: LottieAnimationView
    private val resetHandler = Handler(Looper.getMainLooper())
    private var isShaking = false
    private var isProxySensorActive = false
    private var isLightSensorActive = false

    // Shake üçün lazım olan dəyişənlər
    private var lastShakeTime: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_animation_screen)

        setupEdgeToEdge()
        initUI()
        initSensors()
        initTTS()
    }

    private fun initUI() {
        statusText = findViewById(R.id.statusText)
        layout = findViewById(R.id.main)
        lottieEye = findViewById(R.id.lottieAnimation)
    }

    private fun initSensors() {
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        proxSensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)
        accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    private fun initTTS() {
        textToSpeech = TextToSpeech(this) { status ->
            if (status != TextToSpeech.ERROR) {
                textToSpeech.language = Locale.ENGLISH
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val value = event?.values?.get(0) ?: 0f

        when (event?.sensor?.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                handleShake(event.values[0], event.values[1], event.values[2])
            }

            Sensor.TYPE_LIGHT -> {
                handleLightChange(value)
            }

            Sensor.TYPE_PROXIMITY -> {
                if (value < (proxSensor?.maximumRange ?: 5f)) {
                    triggerEmergencyMode()
                }else {
                    isProxySensorActive = false
                    triggerDefaultMode()
                }
            }
        }
    }

    private fun handleShake(x: Float, y: Float, z: Float) {
        val acceleration = sqrt(x * x + y * y + z * z)
        val currentTime = System.currentTimeMillis()
        if (acceleration > 22f) { // Shake başladı
            isShaking = true
            resetHandler.removeCallbacksAndMessages(null)
            if (currentTime - lastShakeTime > 1000) { // Saniyədə bir dəfə reaksiya ver
                lastShakeTime = currentTime
                layout.setBackgroundColor(Color.parseColor("#4B0082")) // Bənövşəyi (Dizzy)
                statusText.text = getString(R.string.status_dizzy)
                speech(getString(R.string.speech_shake), pitch = 1.5f, rate = 2.0f)
                lottieEye.setAnimation(R.raw.eye_spinning) // Spinner animasiyası
                lottieEye.playAnimation()
            }
            resetHandler.postDelayed({
                isShaking = false
                triggerDefaultMode()
            }, 1000) // 1000 ms = 1 saniyə
        }
    }

    private fun handleLightChange(lux: Float) {
        // Əgər kimsə fənər tutursa (Çox parlaq)
        if (lux > 1000f && !isLightSensorActive){
            isLightSensorActive = true
            layout.setBackgroundColor(Color.GREEN)
            statusText.text = getString(R.string.status_smart)
            speech(getString(R.string.speech_smart), pitch = 1.2f, rate = 1f)
            lottieEye.setAnimation(R.raw.sun_glasses) // Eynəkli göz
            lottieEye.playAnimation()
        }
        // Əgər qaranlıqdırsa
        else if (lux < 10f && !isProxySensorActive ) {
            isLightSensorActive = false
            triggerDefaultMode()
        }
    }

    private fun triggerEmergencyMode() {
        isProxySensorActive= true
        layout.setBackgroundColor(Color.RED)
        statusText.text = getString(R.string.status_emergency)
        speech(getString(R.string.speech_emergency), pitch = 0.7f, rate = 1.2f)
        lottieEye.setAnimation(R.raw.eye) // Əsəbi göz
        lottieEye.playAnimation()
    }

    private fun triggerDefaultMode() {
        if (!isShaking) {
            layout.setBackgroundColor(Color.BLACK)
            statusText.text = "SYSTEM STABLE"
            lottieEye.setAnimation(R.raw.eye_dark)
            lottieEye.playAnimation()
        }
    }

    private fun speech(text: String, pitch: Float = 1.0f, rate: Float = 1f) {
        textToSpeech.setPitch(pitch)
        textToSpeech.setSpeechRate(rate)
        textToSpeech.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    // Professional Sensor İdarəetməsi
    override fun onResume() {
        super.onResume()
        proxSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        lightSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        accelSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this) // Batareya qənaəti üçün mütləqdir
    }

    override fun onDestroy() {
        textToSpeech.stop()
        textToSpeech.shutdown()
        super.onDestroy()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun setupEdgeToEdge() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }
}