package com.example.simplecamera

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var viewFinder: PreviewView
    private lateinit var ivLastPhoto: ImageView
    private lateinit var btnCapture: Button

    private var imageCapture: ImageCapture? = null

    private val requestCode = 10

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        viewFinder = findViewById(R.id.viewFinder)
        ivLastPhoto = findViewById(R.id.ivLastPhoto)
        btnCapture = findViewById(R.id.btnCapture)

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                requestCode
            )
        }

        btnCapture.setOnClickListener { takePhoto() }
    }

    /** Проверка, что разрешение на камеру выдано. */
    private fun allPermissionsGranted() = ContextCompat.checkSelfPermission(
        this, Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED

    /** Запуск камеры через CameraX: привязываем Preview и ImageCapture. */
    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(viewFinder.surfaceProvider)
            }

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageCapture
                )
            } catch (e: Exception) {
                e.printStackTrace()
                toast("Не удалось запустить камеру: ${e.message}")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    /** Снимок сохраняется во внутреннее хранилище (filesDir) и сразу показывается. */
    private fun takePhoto() {
        val capture = imageCapture ?: return

        // Имя файла с датой/временем, чтобы не перезаписывать
        val timestamp = SimpleDateFormat(
            "yyyy-MM-dd_HH-mm-ss-SSS", Locale.US
        ).format(System.currentTimeMillis())
        val photoFile = File(filesDir, "IMG_$timestamp.jpg")

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        capture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    // Показываем миниатюру снятого кадра
                    val bitmap = BitmapFactory.decodeFile(photoFile.absolutePath)
                    ivLastPhoto.setImageBitmap(bitmap)
                    toast(getString(R.string.toast_saved, photoFile.name))
                }

                override fun onError(exc: ImageCaptureException) {
                    exc.printStackTrace()
                    toast(getString(R.string.toast_error, exc.message ?: "unknown"))
                }
            }
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == this.requestCode) {
            if (allPermissionsGranted()) {
                startCamera()
            } else {
                toast(getString(R.string.toast_no_camera))
                finish()
            }
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}