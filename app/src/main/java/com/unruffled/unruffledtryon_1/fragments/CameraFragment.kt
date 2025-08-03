/*
 * Copyright 2023 The TensorFlow Authors. All Rights Reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *             http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.unruffled.unruffledtryon_1.fragments

import android.content.Context
import android.graphics.BitmapFactory
import android.annotation.SuppressLint
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.TextView
import android.widget.Toast
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.Navigation
import com.unruffled.unruffledtryon_1.FaceDetectorHelper
import com.unruffled.unruffledtryon_1.MainViewModel
import com.unruffled.unruffledtryon_1.R
import com.unruffled.unruffledtryon_1.databinding.FragmentCameraBinding
import com.google.mediapipe.tasks.vision.core.RunningMode
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import android.widget.VideoView
import androidx.camera.view.PreviewView
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.io.File
import androidx.viewpager2.widget.ViewPager2
import android.os.Environment
import android.os.Looper
import android.os.Handler
import java.io.FileOutputStream
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.util.Base64
import android.widget.ImageView
import com.bumptech.glide.Glide
import kotlinx.coroutines.delay
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import android.util.Size
import android.media.MediaScannerConnection
import android.widget.LinearLayout
import jp.co.cyberagent.android.gpuimage.GPUImage
import jp.co.cyberagent.android.gpuimage.filter.GPUImageBrightnessFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageFilterGroup
import jp.co.cyberagent.android.gpuimage.filter.GPUImageSharpenFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageBilateralBlurFilter
import jp.co.cyberagent.android.gpuimage.filter.GPUImageContrastFilter



class CameraFragment : Fragment(),FaceDetectorHelper.GestureRecognizerListener,FaceDetectorHelper.DetectorListener  {

    private val TAG = "FaceDetection"

    private var _fragmentCameraBinding: FragmentCameraBinding? = null

    private val fragmentCameraBinding
        get() = _fragmentCameraBinding!!

    private lateinit var faceDetectorHelper: FaceDetectorHelper
    private var defaultNumResults = 1
    private val gestureRecognizerResultAdapter: GestureRecognizerResultsAdapter by lazy {
        GestureRecognizerResultsAdapter().apply {
            updateAdapterSize(defaultNumResults)
        }
    }
    private val viewModel: MainViewModel by activityViewModels()
    private var preview: Preview? = null
    private var imageAnalyzer: ImageAnalysis? = null
    private var camera: Camera? = null
    private var cameraProvider: ProcessCameraProvider? = null

    /** Blocking ML operations are performed using this executor */
    private lateinit var backgroundExecutor: ExecutorService
    private var imageCapture: ImageCapture? = null
    private lateinit var videoView: VideoView
    private lateinit var view_finder :PreviewView
    private lateinit var faceDetectedText: TextView
    private lateinit var countdownText: TextView
    private lateinit var viewPager: ViewPager2
    private lateinit var viewPagerFinalResult: ViewPager2
    private var termsAccepted: Boolean=false
    private var faceDetected: Boolean=false
    private var finalRequestSent:Boolean=false
    private var openPalmDetected: Boolean=false
    private var thumbUpDetected: Boolean=false
    private var thumbDownDetected:Boolean=false
    private var fistDetected:Boolean=false
    private var victoryDetected: Boolean=false
    private var processingStarted: Boolean=false
    private var modelImageCount :Int=0
    private var customerCount :Int=0
    private var currentPage:Int=0
    private var currentResultPage:Int=0
    private var selectedList =  mutableListOf<Int>()
    private var generatedImagePath=mutableListOf<String>()
    private var  imagePaths=listOf<String>()
    private lateinit var borderView: View
    private lateinit var likeImage: ImageView
    private lateinit var commandStep: TextView
    private lateinit var imageRow: LinearLayout
    private lateinit var LLThumpsUp: LinearLayout
    //private lateinit var LLThumpsDown: LinearLayout
    private lateinit var LLOpenPalm: LinearLayout
    private lateinit var LLFist: LinearLayout
    private lateinit var LLVictory: LinearLayout
    override fun onResume() {
        super.onResume()

        // Make sure that all permissions are still present, since the
        // user could have removed them while the app was in paused state.
//        if (!PermissionsFragment.hasPermissions(requireContext())) {
//            Navigation.findNavController(
//                requireActivity(),
//                R.id.fragment_container
//            )
//                .navigate(CameraFragmentDirections.actionCameraToPermissions())
//        }

        backgroundExecutor.execute {
            if (faceDetectorHelper.isClosed()) {
                faceDetectorHelper.setupFaceDetector()
            }
        }
    }

    override fun onPause() {
        super.onPause()

        // save FaceDetector settings
        if(this::faceDetectorHelper.isInitialized) {
            viewModel.setDelegate(faceDetectorHelper.currentDelegate)
            viewModel.setThreshold(faceDetectorHelper.threshold)
            viewModel.setMinHandDetectionConfidence(faceDetectorHelper.minHandDetectionConfidence)
            viewModel.setMinHandTrackingConfidence(faceDetectorHelper.minHandTrackingConfidence)
            viewModel.setMinHandPresenceConfidence(faceDetectorHelper.minHandPresenceConfidence)
            viewModel.setDelegate(faceDetectorHelper.currentDelegate)

            // Close the face detector and release resources
            backgroundExecutor.execute {
                faceDetectorHelper.clearFaceDetector()
                //gestureRecognizerHelper.clearGestureRecognizer()
            }
        }

    }

    override fun onDestroyView() {
        _fragmentCameraBinding = null
        super.onDestroyView()

        // Shut down our background executor.
        backgroundExecutor.shutdown()
        backgroundExecutor.awaitTermination(
            Long.MAX_VALUE,
            TimeUnit.NANOSECONDS
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _fragmentCameraBinding =
            FragmentCameraBinding.inflate(inflater, container, false)
        view_finder=fragmentCameraBinding.root.findViewById(R.id.view_finder)
        faceDetectedText = fragmentCameraBinding.root.findViewById(R.id.faceDetectedText)
        LLThumpsUp=fragmentCameraBinding.root.findViewById<LinearLayout>(R.id.LLThumpsUp)
        //LLThumpsDown=fragmentCameraBinding.root.findViewById<LinearLayout>(R.id.LLThumpsDown)
        LLOpenPalm=fragmentCameraBinding.root.findViewById<LinearLayout>(R.id.LLOpenPalm)
        LLFist=fragmentCameraBinding.root.findViewById<LinearLayout>(R.id.LLFist)
        LLVictory=fragmentCameraBinding.root.findViewById<LinearLayout>(R.id.LLVictory)

        borderView = fragmentCameraBinding.root.findViewById<View>(R.id.borderFrame)
        videoView = fragmentCameraBinding.root.findViewById(R.id.videoView)
        countdownText=fragmentCameraBinding.root.findViewById(R.id.countdownText)
        viewPagerFinalResult=fragmentCameraBinding.root.findViewById<ViewPager2>(R.id.viewPagerFinalResult)
        likeImage=fragmentCameraBinding.root.findViewById(R.id.likeImage)
        imagePaths = getImagePathsFromFolder(Environment.getExternalStorageDirectory().absolutePath+"/ModelImages")
        imagePaths=imagePaths.sorted()
        viewPager = fragmentCameraBinding.root.findViewById<ViewPager2>(R.id.viewPager)
        viewPager.adapter = StorageImageAdapter(imagePaths)
        modelImageCount=imagePaths.size
        commandStep=fragmentCameraBinding.root.findViewById<TextView>(R.id.commandStep)
        selectedList = MutableList(modelImageCount) { 0 }
        imageRow=fragmentCameraBinding.root.findViewById<LinearLayout>(R.id.imageRow)
        try{
            val videoUri = Uri.parse("android.resource://${requireContext().packageName}/${R.raw.promo_video}")
            videoView.setVideoURI(videoUri)

            videoView.setOnPreparedListener { mediaPlayer ->
                mediaPlayer.isLooping = true
                mediaPlayer.start()
            }

            videoView.setOnCompletionListener {
                videoView.start() // fallback loop if needed
            }
        }
        catch (e:Exception)
        {
            Log.e("Video Play","Error"+e.message)
        }

        return fragmentCameraBinding.root
    }
    private fun higlightOptionBG(ll: LinearLayout)
    {
        ll.setBackgroundColor(Color.parseColor("#EAB676"))
    }
    private fun resetOptionBG()
    {
        LLThumpsUp.setBackgroundColor(Color.parseColor("#EEEEE4"))
        //LLThumpsDown.setBackgroundColor(Color.parseColor("#EEEEE4"))
        LLOpenPalm.setBackgroundColor(Color.parseColor("#EEEEE4"))
        LLFist.setBackgroundColor(Color.parseColor("#EEEEE4"))
        LLVictory.setBackgroundColor(Color.parseColor("#EEEEE4"))
    }

    @SuppressLint("MissingPermission")
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        with(fragmentCameraBinding.recyclerviewResults) {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = gestureRecognizerResultAdapter
        }

        // Initialize our background executor
        backgroundExecutor = Executors.newSingleThreadExecutor()

        // Create the FaceDetectionHelper that will handle the inference

        backgroundExecutor.execute {
            faceDetectorHelper =
                FaceDetectorHelper(
                    context = requireContext(),
                    threshold = viewModel.currentThreshold,
                    currentDelegate = viewModel.currentDelegate,
                    minHandDetectionConfidence = viewModel.currentMinHandDetectionConfidence,
                    minHandTrackingConfidence = viewModel.currentMinHandTrackingConfidence,
                    minHandPresenceConfidence = viewModel.currentMinHandPresenceConfidence,
                    faceDetectorListener = this,
                    gestureRecognizerListener = this,
                    runningMode = RunningMode.LIVE_STREAM
                )

            // Wait for the views to be properly laid out
            fragmentCameraBinding.viewFinder.post {
                // Set up the camera and its use cases
                setUpCamera()
            }
        }

    }

    // Update the values displayed in the bottom sheet. Reset detector.
    private fun updateControlsUi() {

        backgroundExecutor.execute {
            faceDetectorHelper.clearFaceDetector()
            faceDetectorHelper.setupFaceDetector()
        }

        //fragmentCameraBinding.overlay.clear()
    }

    // Initialize CameraX, and prepare to bind the camera use cases
    private fun setUpCamera() {
        val cameraProviderFuture =
            ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture.addListener(
            {
                // CameraProvider
                cameraProvider = cameraProviderFuture.get()

                // Build and bind the camera use cases
                bindCameraUseCases()
            },
            ContextCompat.getMainExecutor(requireContext())
        )
    }

    // Declare and bind preview, capture and analysis use cases
    @SuppressLint("UnsafeOptInUsageError")
    private fun bindCameraUseCases() {

        // CameraProvider
        val cameraProvider =
            cameraProvider
                ?: throw IllegalStateException("Camera initialization failed.")

        // CameraSelector - makes assumption that we're only using the back camera
        val cameraSelector =
            CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_FRONT).build()

        // Preview. Only using the 4:3 ratio because this is the closest to our models
        preview =
            Preview.Builder()
                .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                .setTargetRotation(fragmentCameraBinding.viewFinder.display.rotation)
                .build()

        imageAnalyzer =
            ImageAnalysis.Builder()
                .setTargetAspectRatio(AspectRatio.RATIO_4_3)
                .setTargetRotation(fragmentCameraBinding.viewFinder.display.rotation)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()
                .also {

                    it.setAnalyzer(
                        backgroundExecutor,
                        faceDetectorHelper::detectLivestreamFrame
                    )

                }

        // Must unbind the use-cases before rebinding them
        cameraProvider.unbindAll()

        try {
            imageCapture = ImageCapture.Builder()
                .setTargetResolution(Size(360, 640))
                .setTargetRotation(view_finder.display.rotation)
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()
            // A variable number of use-cases can be passed here -
            // camera provides access to CameraControl & CameraInfo
            cameraProvider.unbindAll()
            camera = cameraProvider.bindToLifecycle(
                this,
                cameraSelector,
                preview,
                imageAnalyzer,
                imageCapture
            )

            // Attach the viewfinder's surface provider to preview use case
            preview?.setSurfaceProvider(fragmentCameraBinding.viewFinder.surfaceProvider)
        } catch (exc: Exception) {
            Log.e(TAG, "Use case binding failed", exc)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        imageAnalyzer?.targetRotation =
            fragmentCameraBinding.viewFinder.display.rotation
    }
    fun convertJpegToPng(jpegFile: File, context: Context): File? {
        return try {
            // Step 1: Decode JPEG to Bitmap
            val bitmap = BitmapFactory.decodeFile(jpegFile.absolutePath)
            val gpuImage = GPUImage(requireContext())
            gpuImage.setImage(bitmap) // Bitmap from camera or gallery

// Stack of beautifying filters
            val filters = GPUImageFilterGroup(
                listOf(
                    GPUImageBilateralBlurFilter(),           // Smooth skin, preserve edges
                    GPUImageBrightnessFilter(0.15f),     // Lighten the image slightly
                    GPUImageContrastFilter(1.1f),        // Enhance contrast a bit
                    GPUImageSharpenFilter(1.0f)
                )
            )

            gpuImage.setFilter(filters)

            val finalBitmap = gpuImage.bitmapWithFilterApplied
            //imageView.setImageBitmap(finalBitmap)
            //val pngFile = resizeAndSavePNG(bitmap,1080,requireContext(),jpegFile.nameWithoutExtension +"resize.png")
            // Step 2: Create new PNG file
            val pngFile = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                jpegFile.nameWithoutExtension + ".png"
            )

            // Step 3: Save as PNG
            FileOutputStream(pngFile).use { out ->
                //finalBitmap.compress(Bitmap.CompressFormat.PNG, 15, out)
                bitmap.compress(Bitmap.CompressFormat.PNG, 15, out)
            }

            // Optional: Notify media scanner
            MediaScannerConnection.scanFile(
                context,
                arrayOf(pngFile.absolutePath),
                arrayOf("image/png"),
                null
            )

            pngFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    private fun takePhoto()
    {
        val imageCapture = imageCapture ?: return
        customerCount+=1
        val photoFile = File(
            requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES),
            "customer_$customerCount.jpeg"
        )
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(requireContext()),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    finalRequestSent=true
                    processingStarted=true
                    var pngFile=convertJpegToPng(photoFile,requireContext())
//                    val pngFile = File(
//                        context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
//                        jpegFile.nameWithoutExtension + ".png"
//                    )
                    faceDetectedText.text="Picture taken successfully. Please look at the collection in the shop " +
                            "while we are generating try-on images"

                    for ((i,value)  in selectedList.withIndex())
                    {
                        if(value==1){
                            if(pngFile!=null)
                            {
                                var custURl=pngFile.absolutePath
                                sendModelRequest(i,custURl,"tops")
                            }else{
                                faceDetectedText.text="Not able to convert to PNG"
                            }

                        }
                    }
                    viewPagerFinalResult.adapter= ImageSliderAdapter(generatedImagePath)
                    viewPagerFinalResult.visibility=View.VISIBLE
                    Toast.makeText(requireContext(), "Saved: ${photoFile.absolutePath}", Toast.LENGTH_SHORT).show()
                }

                override fun onError(exc: ImageCaptureException) {
                    Log.e("CameraX", "Photo capture failed: ${exc.message}", exc)
                }
            }
        )

    }
    private fun changeImage(isModelImage:Boolean, isMoveForward:Boolean) {
        var count = 2
        val handler = Handler(Looper.getMainLooper())

        val runnable = object : Runnable {
            override fun run() {
                if (count > 0) {
                    count--
                    handler.postDelayed(this, 1000)
                } else {
                    likeImage.visibility=View.GONE
                    commandStep.visibility=View.GONE
                    resetOptionBG()
                    if(isModelImage)
                    {
                        if(isMoveForward)
                        {
                            currentPage = (currentPage + 1) % modelImageCount
                        }else
                        {
                            if (currentPage>0){
                                currentPage = currentPage - 1
                            }else{
                                currentPage=modelImageCount-1
                            }

                        }
                        val background = borderView.background as GradientDrawable

                        if(selectedList[currentPage]==1)
                        {
                            background.setColor(Color.GREEN)
                            //likeImage.visibility=View.VISIBLE
                        }else
                        {
                            background.setColor(Color.TRANSPARENT)
                            //likeImage.visibility=View.GONE
                        }

                        viewPager.currentItem = currentPage
                    }else{
                        if(isMoveForward)
                        {
                            currentResultPage = (currentResultPage + 1) % generatedImagePath.size
                        }else
                        {
                            if(currentResultPage>0)
                            {
                                currentResultPage=currentResultPage-1
                            }else
                            {
                                currentResultPage=generatedImagePath.size-1
                            }
                        }
                        viewPagerFinalResult.currentItem = currentResultPage
                    }

                }
            }
        }
        handler.post(runnable)
    }
    private fun startCountdown() {
        countdownText.visibility = View.VISIBLE
        var count = 5
        val handler = Handler(Looper.getMainLooper())

        val runnable = object : Runnable {
            override fun run() {
                if (count > 0) {
                    countdownText.text = count.toString()
                    count--
                    handler.postDelayed(this, 1000)
                } else {
                    countdownText.text = ""
                    countdownText.visibility = View.GONE
                    takePhoto()
                }
            }
        }
        handler.post(runnable)
    }

    override fun onGestureResults(
        resultBundle: FaceDetectorHelper.GResultBundle
    ) {
        activity?.runOnUiThread {
            if (_fragmentCameraBinding != null) {

                // Show result of recognized gesture
                val gestureCategories = resultBundle.results.first().gestures()
                if(!termsAccepted)
                {
                    if(gestureCategories.isNotEmpty()){
                        var category=gestureCategories.first().first()
                        if(!thumbUpDetected && category!=null && category.categoryName()=="Thumb_Up" && category.score()>0.6f)
                        {
                            val handler = Handler(Looper.getMainLooper())
                            termsAccepted=true
                            currentPage=0
                            viewPager.currentItem=0
                            view_finder.visibility=View.VISIBLE
                            viewPager.visibility=View.VISIBLE
                            faceDetectedText.text="Term Accepted"
                            faceDetectedText.visibility=View.VISIBLE
                            thumbUpDetected=true
                            imageRow.visibility=View.VISIBLE
                            videoView.visibility=View.GONE

                        }
                    }
                }else
                {
                    if(gestureCategories.isNotEmpty() && !finalRequestSent){
                        view_finder.visibility=View.VISIBLE
                        var category=gestureCategories.first().first()
                        if(!openPalmDetected && category!=null && category.categoryName()=="Open_Palm" && category.score()>0.6f)
                        {
                            commandStep.text="Detected, going to the next page"
                            commandStep.visibility=View.VISIBLE
                            resetOptionBG()
                            higlightOptionBG(LLOpenPalm)
                            changeImage(true,true)
                            openPalmDetected=true
                            victoryDetected=false
                            thumbUpDetected=false
                            thumbDownDetected=false
                            fistDetected=false
                        }
                        else if(!fistDetected && category!=null && category.categoryName()=="Closed_Fist" && category.score()>0.6f)
                        {
                            commandStep.text="Detected, going back to previous page"
                            commandStep.visibility=View.VISIBLE
                            resetOptionBG()
                            higlightOptionBG(LLFist)
                            changeImage(true,false)
                            openPalmDetected=false
                            victoryDetected=false
                            thumbUpDetected=false
                            fistDetected=true
                            thumbDownDetected=false
                        }
                        else if(!thumbUpDetected && category!=null && category.categoryName()=="Thumb_Up" && category.score()>0.6f)
                        {

                            selectedList[currentPage]=1
                            resetOptionBG()
                            higlightOptionBG(LLThumpsUp)
                            faceDetectedText.text="Taking your picture"
                            val background =borderView.background as GradientDrawable
                            background.setColor(Color.TRANSPARENT)
                            startCountdown()
                            currentResultPage=0
                            viewPagerFinalResult.currentItem=0
                            viewPager.visibility= View.GONE

                            openPalmDetected=false
                            victoryDetected=false
                            thumbUpDetected=true
                            thumbDownDetected=false
                            fistDetected=false
                        }else if(!victoryDetected && category!=null && category.categoryName()=="Victory" && category.score()>0.6f)
                        {
                            resetOptionBG()
                            likeImage.visibility=View.GONE
                            commandStep.visibility=View.GONE
                            viewPagerFinalResult.adapter= ImageSliderAdapter(mutableListOf())
                            selectedList=MutableList(modelImageCount) { 0 }
                            openPalmDetected=false
                            victoryDetected=true
                            thumbUpDetected=false
                            processingStarted=false
                            thumbDownDetected=false
                            fistDetected=false
                            imageRow.visibility=View.GONE
                            termsAccepted=false
                            finalRequestSent=false
                            videoView.visibility=View.VISIBLE
                            viewPager.visibility=View.GONE
                            viewPagerFinalResult.visibility=View.GONE
                            faceDetectedText.visibility=View.GONE
                        }
                        else if(category.categoryName()=="None" && category.score()>0.6f)
                        {
                            resetOptionBG()
                            likeImage.visibility=View.GONE
                            commandStep.visibility=View.GONE
                            openPalmDetected=false
                            victoryDetected=false
                            thumbUpDetected=false
                            thumbDownDetected=false
                            fistDetected=false
                        }
                    }else if(gestureCategories.isNotEmpty() && finalRequestSent)
                    {

                        view_finder.visibility=View.VISIBLE

                        var category=gestureCategories.first().first()
                        if(!openPalmDetected && category!=null && category.categoryName()=="Open_Palm" && category.score()>0.6f)
                        {
//                                likeImage.setImageResource(R.drawable.palm)
//                                likeImage.visibility=View.VISIBLE
                            resetOptionBG()
                            higlightOptionBG(LLOpenPalm)
                            commandStep.text="Detected, going next"
                            commandStep.visibility=View.VISIBLE
                            changeImage(false,true)
                            openPalmDetected=true
                            victoryDetected=false
                            thumbUpDetected=false
                            thumbDownDetected=false
                            fistDetected=false
                        }
                        else if(!thumbUpDetected && category!=null && category.categoryName()=="Thumb_Up" && category.score()>0.6f)
                        {
                            resetOptionBG()
                            higlightOptionBG(LLThumpsUp)
                            commandStep.text="Detected, going next"
                            commandStep.visibility=View.VISIBLE
                            changeImage(false,true)
                            openPalmDetected=false
                            victoryDetected=false
                            thumbUpDetected=true
                            fistDetected=false
                            thumbDownDetected=false
                        }else if(!fistDetected && category!=null && category.categoryName()=="Closed_Fist" && category.score()>0.6f)
                        {
//                                likeImage.setImageResource(R.drawable.fist)
//                                likeImage.visibility=View.VISIBLE
                            resetOptionBG()
                            higlightOptionBG(LLFist)
                            commandStep.text="Detected, going back"
                            commandStep.visibility=View.VISIBLE
                            changeImage(false,false)
                            openPalmDetected=false
                            victoryDetected=false
                            thumbUpDetected=false
                            fistDetected=true
                            thumbDownDetected=false
                        }
                        else if(!victoryDetected && category!=null && category.categoryName()=="Victory" && category.score()>0.6f)
                        {
                            resetOptionBG()
                            likeImage.visibility=View.GONE
                            commandStep.visibility=View.GONE
                            viewPagerFinalResult.adapter= ImageSliderAdapter(mutableListOf())
                            selectedList=MutableList(modelImageCount) { 0 }
                            openPalmDetected=false
                            victoryDetected=true
                            thumbUpDetected=false
                            processingStarted=false
                            thumbDownDetected=false
                            fistDetected=false
                            imageRow.visibility=View.GONE
                            termsAccepted=false
                            finalRequestSent=false
                            videoView.visibility=View.VISIBLE
                            viewPager.visibility=View.GONE
                            viewPagerFinalResult.visibility=View.GONE
                            faceDetectedText.visibility=View.GONE
                        }else if(category.categoryName()=="None" && category.score()>0.6f)
                        {
                            resetOptionBG()
                            likeImage.visibility=View.GONE
                            commandStep.visibility=View.GONE
                            openPalmDetected=false
                            victoryDetected=false
                            thumbUpDetected=false
                            thumbDownDetected=false
                            fistDetected=false
                        }
                    }else
                    {
                        resetOptionBG()
                        likeImage.visibility=View.GONE
                        commandStep.visibility=View.GONE
                        openPalmDetected=false
                        victoryDetected=false
                        thumbUpDetected=false
                        thumbDownDetected=false
                        fistDetected=false
                    }
                }

                if (gestureCategories.isNotEmpty()) {
                    gestureRecognizerResultAdapter.updateResults(
                        gestureCategories.first()
                    )
                } else {
                    gestureRecognizerResultAdapter.updateResults(emptyList())
                }

            }
        }
    }
    fun imageFileToBase64(filePath: String): String? {
        return try {
            val file = File(filePath)
            val bytes = file.readBytes()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun resizeAndSavePNG(
        originalBitmap: Bitmap,
        maxWidth: Int,
        context: Context,
        filename: String = "resized_image.png"
    ): File {
        // Resize proportionally
        val aspectRatio = originalBitmap.width.toFloat() / originalBitmap.height
        val targetWidth = maxWidth
        val targetHeight = (targetWidth / aspectRatio).toInt()

        val resizedBitmap = Bitmap.createScaledBitmap(originalBitmap, targetWidth, targetHeight, true)

        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), filename)
        FileOutputStream(file).use { fos ->
            resizedBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }

        return file
    }

    private fun sendSingleReq(index:Int,garmentImageBase64:String,modelImageBase64:String,cat:String)
    {
        lifecycleScope.launch {
            try {
                val response = FashionAIApiClient.api.sendFashionAIPost(APIRequest( model_name = "tryon-v1.6",
                    inputs = RequestInput(model_image = "data:image/png;base64, ${modelImageBase64}",
                        garment_image = "data:image/png;base64, ${garmentImageBase64}",
                        category = cat)))
                if (response.isSuccessful) {
                    val result = response.body()
                    var predictionId= result?.id
                    while (true && predictionId!=null) {
                        try {

                            val response = FashionAIApiClient.api.getResponse(predictionId)
                            if (response.isSuccessful) {
                                val result = response.body()
                                if (result?.status == "completed") {
                                    // ✅ Load the image
                                    generatedImagePath[index]=result.output[0]
                                    viewPagerFinalResult.adapter = ImageSliderAdapter(generatedImagePath)
                                    viewPagerFinalResult.visibility=View.VISIBLE

                                    break // ✅ Stop polling
                                }else if(result?.status=="failed"){
                                    faceDetectedText.text="Please try again. API not able to identify the model."
                                } else {
                                    faceDetectedText.text="Still processing... retrying"
                                    Log.d("Polling", "Still processing... retrying")
                                }
                            } else {
                                Log.e("Polling", "Error: ${response.code()}")
                                faceDetectedText.text="ErrorL1:"+response.code()
                                break
                            }
                        } catch (e: Exception) {
                            Log.e("Polling", "Exception: ${e.message}")
                            faceDetectedText.text="Error2:"+e.message
                            break
                        }

                        delay(5000) // wait 5 seconds
                    }
                    Log.d("API", "Status: ${result?.error}")
                    faceDetectedText.text="Error3:"+result?.error

                } else {
                    Log.e("API", "Error: ${response.code()}")
                    faceDetectedText.text="Error4:"+response.code()
                }
            } catch (e: Exception) {
                Log.e("API", "Exception: ${e.message}")
                faceDetectedText.text="Error5:"+e.message

            }
        }
    }
    private fun sendModelRequest(index:Int, modelImageUrl:String, cat:String)
    {
        var folderNameList=mutableListOf("/FullSSDark1","/FullSSDark2", "/FullSSLight1","/FullSSLight2",
            "/PoloStandOut1","/PoloStandOut2", "/PoloClassic1","/PoloClassic2", "/TShirt1","/TShirt2", "/HalfShirtPattern"
            , "/HalfShirtCheck1","/HalfShirtCheck2","/FullShirtCheck3","/FullShirtCheck2","/FullShirtCheck1")
        var path=Environment.getExternalStorageDirectory().absolutePath+folderNameList[index]
        var imagePathList=getImagePathsFromFolder(path)
        generatedImagePath=MutableList(imagePathList.size){""}
        var modelImageBase64=imageFileToBase64(modelImageUrl)
        for ((i,p) in imagePathList.withIndex()) {
            var garmentImageBase64=imageFileToBase64(p)
            var count = i
            val handler = Handler(Looper.getMainLooper())

            val runnable = object : Runnable {
                override fun run() {
                    if (count > 0) {
                        count--
                        handler.postDelayed(this, 1000)
                    } else {
                        if(garmentImageBase64!=null && modelImageBase64!=null)
                        {
                            sendSingleReq(i,garmentImageBase64,modelImageBase64,cat)
                        }

                    }
                }
            }
            handler.post(runnable)
        }

    }
    override fun onFaceResults(resultBundle: FaceDetectorHelper.ResultBundle) {

    }
    // Update UI after faces have been detected. Extracts original image height/width
    // to scale and place bounding boxes properly through OverlayView
//    override fun onFaceResults(resultBundle: FaceDetectorHelper.ResultBundle) {
//        activity?.runOnUiThread {
//            if (_fragmentCameraBinding != null) {
//                val detectionResult = resultBundle.fresults[0]
//                // Pass necessary information to OverlayView for drawing on the canvas
//                if(!processingStarted)
//                {
//
//                    if(!termsAccepted)
//                    {
//                        likeImage.visibility=View.GONE
//                        detectionResult?.let {
//                            for (detection in it.detections()) {
//
//                                viewPagerFinalResult.visibility=View.VISIBLE
//                                if(detection.categories()[0].score()>0.5)
//                                {
//                                    view_finder.visibility=View.VISIBLE
//                                    videoView.visibility=View.GONE
//                                    faceDetectedText.visibility=View.VISIBLE
//                                    faceDetected=true
//                                    viewPager.visibility=View.GONE
//                                    openPalmDetected=false
//                                    victoryDetected=false
//                                    thumbUpDetected=false
//                                    thumbDownDetected=false
//                                    fistDetected=false
//
//
//                                }else{
//                                    view_finder.visibility=View.GONE
//                                    videoView.visibility=View.VISIBLE
//                                    faceDetectedText.visibility=View.GONE
//                                    viewPagerFinalResult.visibility=View.GONE
//                                    faceDetected=false
//                                    viewPager.visibility=View.GONE
//                                    openPalmDetected=false
//                                    victoryDetected=false
//                                    thumbDownDetected=false
//                                    fistDetected=false
//                                    thumbUpDetected=false
//                                    finalRequestSent=false
//                                    selectedList=MutableList(modelImageCount){0}
//                                    imageRow.visibility=View.GONE
//                                }
//                            }
//                            if(it.detections().isEmpty())
//                            {
//                                view_finder.visibility=View.GONE
//                                videoView.visibility=View.VISIBLE
//                                faceDetectedText.visibility=View.GONE
//                                viewPagerFinalResult.visibility=View.GONE
//                                faceDetected=false
//                                viewPager.visibility=View.GONE
//                                openPalmDetected=false
//                                victoryDetected=false
//                                thumbDownDetected=false
//                                fistDetected=false
//                                thumbUpDetected=false
//                                finalRequestSent=false
//                                generatedImagePath=mutableListOf<String>()
//                                selectedList=MutableList(modelImageCount){0}
//                                imageRow.visibility=View.GONE
//                            }
//                        }
//                    }else
//                    {
//                        detectionResult?.let{
//                            if(it.detections().isEmpty())
//                            {
//                                view_finder.visibility=View.GONE
//                                videoView.visibility=View.VISIBLE
//                                faceDetectedText.visibility=View.GONE
//                                faceDetectedText.text="By continuing, you agree to let us take your photo using your device’s camera. " +
//                                        "The photo will be securely processed by our AI system to generate try-on images. " +
//                                        "Your image will not be shared and will only be used for this purpose. For more details, please ask our staff."+
//                                        "Show thumps up to accept the terms."
//                                faceDetected=false
//                                viewPager.visibility=View.GONE
//                                termsAccepted=false
//                                openPalmDetected=false
//                                victoryDetected=false
//                                thumbDownDetected=false
//                                fistDetected=false
//                                thumbUpDetected=false
//                                finalRequestSent=false
//                                generatedImagePath=mutableListOf<String>()
//                                selectedList=MutableList(modelImageCount){0}
//                                imageRow.visibility=View.GONE
//                            }
//                        }
//                    }
//                }
//            }
//        }
//    }

    fun getImagePathsFromFolder(path: String): List<String> {
        val dir = File(path)
        return dir.listFiles { file -> file.isFile && file.name.endsWith(".png", true) }?.map {
            it.absolutePath
        } ?: emptyList()

    }
    override fun onFaceError(error: String, errorCode: Int) {
        activity?.runOnUiThread {
            Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show()

        }
    }
    override fun onGestureError(error: String, errorCode: Int) {
        activity?.runOnUiThread {
            Toast.makeText(requireContext(), error, Toast.LENGTH_SHORT).show()

        }
    }
}