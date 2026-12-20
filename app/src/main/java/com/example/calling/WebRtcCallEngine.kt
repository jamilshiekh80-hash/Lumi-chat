package com.example.calling

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import com.example.data.CallSignal
import com.example.data.IceCandidateDoc
import com.example.data.LumiRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.concurrent.atomic.AtomicBoolean

class WebRtcCallEngine(
    context: Context,
    private val repository: LumiRepository,
    private val signalId: String,
    private val currentUserId: String,
    private val peerUid: String,
    private val isCaller: Boolean,
    private val isVideoCall: Boolean,
    private val stunServerUrl: String,
    private val turnServerUrl: String
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val disposed = AtomicBoolean(false)

    val eglBase: EglBase = EglBase.create()

    private val _mediaState = MutableStateFlow("Connecting audio...")
    val mediaState: StateFlow<String> = _mediaState.asStateFlow()

    private val _isMediaConnected = MutableStateFlow(false)
    val isMediaConnected: StateFlow<Boolean> = _isMediaConnected.asStateFlow()

    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var remoteVideoTrack: VideoTrack? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private var localRenderer: SurfaceViewRenderer? = null
    private var remoteRenderer: SurfaceViewRenderer? = null

    private var signalJob: Job? = null
    private var iceJob: Job? = null

    private val seenCandidateIds = mutableSetOf<String>()
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()
    private var offerSent = false
    private var remoteOfferApplied = false
    private var answerSent = false
    private var remoteAnswerApplied = false
    private var remoteDescriptionSet = false

    fun start(speakerOn: Boolean) {
        try {
            configureAudioMode(speakerOn)
            initFactory()
            createPeerConnection()
            setupLocalTracks()
            observeSignaling()
        } catch (e: Exception) {
            _mediaState.value = "Audio setup error: ${e.message ?: "check permissions"}"
        }
    }

    fun attachLocalRenderer(renderer: SurfaceViewRenderer) {
        if (disposed.get()) return
        try {
            localRenderer = renderer
            renderer.init(eglBase.eglBaseContext, null)
            renderer.setMirror(true)
            renderer.setEnableHardwareScaler(true)
            localVideoTrack?.addSink(renderer)
        } catch (_: Exception) {
        }
    }

    fun attachRemoteRenderer(renderer: SurfaceViewRenderer) {
        if (disposed.get()) return
        try {
            remoteRenderer = renderer
            renderer.init(eglBase.eglBaseContext, null)
            renderer.setMirror(false)
            renderer.setEnableHardwareScaler(true)
            remoteVideoTrack?.addSink(renderer)
        } catch (_: Exception) {
        }
    }

    fun setMicMuted(muted: Boolean) {
        try {
            localAudioTrack?.setEnabled(!muted)
            audioManager?.isMicrophoneMute = muted
        } catch (_: Exception) {
        }
    }

    fun setCameraOff(off: Boolean) {
        try {
            localVideoTrack?.setEnabled(!off)
        } catch (_: Exception) {
        }
    }

    fun setSpeakerphone(enabled: Boolean) {
        try {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val targetType = if (enabled) AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                else AudioDeviceInfo.TYPE_BUILTIN_EARPIECE
                val device = audioManager?.availableCommunicationDevices?.firstOrNull {
                    it.type == targetType
                }
                if (device != null) {
                    audioManager.setCommunicationDevice(device)
                } else {
                    @Suppress("DEPRECATION")
                    audioManager?.isSpeakerphoneOn = enabled
                }
            } else {
                @Suppress("DEPRECATION")
                audioManager?.isSpeakerphoneOn = enabled
            }
        } catch (_: Exception) {
        }
    }

    private fun configureAudioMode(speakerOn: Boolean) {
        try {
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            audioManager?.requestAudioFocus(
                null,
                AudioManager.STREAM_VOICE_CALL,
                AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
            )
            setSpeakerphone(speakerOn)
        } catch (_: Exception) {
        }
    }

    private fun initFactory() {
        synchronized(WebRtcInitLock) {
            if (!webrtcInitialized) {
                val initOptions = PeerConnectionFactory.InitializationOptions.builder(appContext)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions()
                PeerConnectionFactory.initialize(initOptions)
                webrtcInitialized = true
            }
        }

        val audioModule = JavaAudioDeviceModule.builder(appContext)
            .setUseHardwareAcousticEchoCanceler(true)
            .setUseHardwareNoiseSuppressor(true)
            .createAudioDeviceModule()

        val encoderFactory = DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true)
        val decoderFactory = DefaultVideoDecoderFactory(eglBase.eglBaseContext)

        factory = PeerConnectionFactory.builder()
            .setAudioDeviceModule(audioModule)
            .setVideoEncoderFactory(encoderFactory)
            .setVideoDecoderFactory(decoderFactory)
            .createPeerConnectionFactory()

        audioModule.release()
    }

    private fun buildIceServers(): List<PeerConnection.IceServer> {
        val list = mutableListOf<PeerConnection.IceServer>()
        val stunList = listOfNotNull(
            stunServerUrl.trim().takeIf { it.startsWith("stun:") || it.startsWith("stuns:") },
            "stun:stun.l.google.com:19302",
            "stun:stun1.l.google.com:19302",
            "stun:stun2.l.google.com:19302"
        ).distinct()

        stunList.forEach { url ->
            list.add(PeerConnection.IceServer.builder(url).createIceServer())
        }

        val trimmedTurn = turnServerUrl.trim()
        if (trimmedTurn.startsWith("turn:") || trimmedTurn.startsWith("turns:")) {
            // Support optional format "turn:host:port|user|pass" or plain "turn:host:port"
            val parts = trimmedTurn.split("|")
            val builder = PeerConnection.IceServer.builder(parts[0].trim())
            if (parts.size >= 3) {
                builder.setUsername(parts[1].trim()).setPassword(parts[2].trim())
            }
            list.add(builder.createIceServer())
        }
        return list
    }

    private fun createPeerConnection() {
        val rtcConfig = PeerConnection.RTCConfiguration(buildIceServers()).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
        }

        val observer = object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState?) {}

            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                when (state) {
                    PeerConnection.IceConnectionState.CONNECTED,
                    PeerConnection.IceConnectionState.COMPLETED -> {
                        _isMediaConnected.value = true
                        _mediaState.value = "Live audio connected"
                    }
                    PeerConnection.IceConnectionState.CHECKING -> {
                        _mediaState.value = "Connecting peer..."
                    }
                    PeerConnection.IceConnectionState.DISCONNECTED -> {
                        _mediaState.value = "Reconnecting..."
                    }
                    PeerConnection.IceConnectionState.FAILED -> {
                        _mediaState.value = "Network blocked (try Wi-Fi or TURN)"
                    }
                    PeerConnection.IceConnectionState.CLOSED -> {
                        _isMediaConnected.value = false
                    }
                    else -> {}
                }
            }

            override fun onIceConnectionReceivingChange(receiving: Boolean) {}

            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}

            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null || disposed.get()) return
                scope.launch {
                    repository.addIceCandidate(
                        signalId = signalId,
                        peerUid = peerUid,
                        sdpMid = candidate.sdpMid ?: "",
                        sdpMLineIndex = candidate.sdpMLineIndex,
                        candidate = candidate.sdp
                    )
                }
            }

            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}

            override fun onAddStream(stream: MediaStream?) {
                val track = stream?.videoTracks?.firstOrNull() ?: return
                attachRemoteVideoTrack(track)
            }

            override fun onTrack(transceiver: RtpTransceiver?) {
                val track = transceiver?.receiver?.track()
                if (track is VideoTrack) {
                    attachRemoteVideoTrack(track)
                }
            }

            override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                val track = receiver?.track()
                if (track is VideoTrack) {
                    attachRemoteVideoTrack(track)
                }
            }

            override fun onRemoveStream(stream: MediaStream?) {}
            override fun onDataChannel(channel: DataChannel?) {}
            override fun onRenegotiationNeeded() {}
        }

        peerConnection = factory?.createPeerConnection(rtcConfig, observer)
    }

    private fun attachRemoteVideoTrack(track: VideoTrack) {
        remoteVideoTrack = track
        track.setEnabled(true)
        remoteRenderer?.let { renderer ->
            try {
                track.addSink(renderer)
            } catch (_: Exception) {
            }
        }
    }

    private fun setupLocalTracks() {
        val pcFactory = factory ?: return
        val pc = peerConnection ?: return

        val audioConstraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
        }

        audioSource = pcFactory.createAudioSource(audioConstraints)
        localAudioTrack = pcFactory.createAudioTrack("lumichat_audio_0", audioSource).apply {
            setEnabled(true)
            setVolume(1.0)
        }
        pc.addTrack(localAudioTrack, listOf("lumichat_stream"))

        if (isVideoCall) {
            try {
                val capturer = createCameraCapturer()
                if (capturer != null) {
                    videoCapturer = capturer
                    surfaceTextureHelper = SurfaceTextureHelper.create("LumiVideoCapture", eglBase.eglBaseContext)
                    videoSource = pcFactory.createVideoSource(capturer.isScreencast)
                    capturer.initialize(surfaceTextureHelper, appContext, videoSource?.capturerObserver)
                    capturer.startCapture(640, 480, 24)
                    localVideoTrack = pcFactory.createVideoTrack("lumichat_video_0", videoSource).apply {
                        setEnabled(true)
                    }
                    pc.addTrack(localVideoTrack, listOf("lumichat_stream"))
                    localRenderer?.let { localVideoTrack?.addSink(it) }
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun createCameraCapturer(): CameraVideoCapturer? {
        val enumerator = Camera2Enumerator(appContext)
        val devices = enumerator.deviceNames
        val front = devices.firstOrNull { enumerator.isFrontFacing(it) }
        val fallback = devices.firstOrNull()
        val chosen = front ?: fallback ?: return null
        return enumerator.createCapturer(chosen, null)
    }

    private fun observeSignaling() {
        // Caller sends SDP offer immediately
        if (isCaller && !offerSent) {
            offerSent = true
            createAndSendOffer()
        }

        signalJob = scope.launch {
            repository.observeCallSignal(signalId)
                .catch { }
                .collect { signal ->
                    if (signal == null || disposed.get()) return@collect
                    handleSignalUpdate(signal)
                }
        }

        iceJob = scope.launch {
            repository.observeIceCandidates(signalId)
                .catch { }
                .collect { candidates ->
                    if (disposed.get()) return@collect
                    handleRemoteCandidates(candidates)
                }
        }
    }

    private fun createAndSendOffer() {
        val pc = peerConnection ?: return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (isVideoCall) "true" else "false"))
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null || disposed.get()) return
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        scope.launch {
                            repository.updateCallSdpOffer(signalId, desc.description)
                        }
                    }
                }, desc)
            }
        }, constraints)
    }

    private fun handleSignalUpdate(signal: CallSignal) {
        val pc = peerConnection ?: return
        if (!isCaller && !remoteOfferApplied && signal.sdpOffer.startsWith("v=0")) {
            remoteOfferApplied = true
            val offer = SessionDescription(SessionDescription.Type.OFFER, signal.sdpOffer)
            pc.setRemoteDescription(object : SimpleSdpObserver() {
                override fun onSetSuccess() {
                    remoteDescriptionSet = true
                    flushPendingCandidates()
                    if (!answerSent) {
                        answerSent = true
                        createAndSendAnswer()
                    }
                }
            }, offer)
        } else if (isCaller && !remoteAnswerApplied && signal.sdpAnswer.startsWith("v=0")) {
            remoteAnswerApplied = true
            val answer = SessionDescription(SessionDescription.Type.ANSWER, signal.sdpAnswer)
            pc.setRemoteDescription(object : SimpleSdpObserver() {
                override fun onSetSuccess() {
                    remoteDescriptionSet = true
                    flushPendingCandidates()
                }
            }, answer)
        }
    }

    private fun createAndSendAnswer() {
        val pc = peerConnection ?: return
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (isVideoCall) "true" else "false"))
        }
        pc.createAnswer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (desc == null || disposed.get()) return
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        scope.launch {
                            repository.updateCallSdpAnswer(signalId, desc.description)
                        }
                    }
                }, desc)
            }
        }, constraints)
    }

    private fun handleRemoteCandidates(docs: List<IceCandidateDoc>) {
        val pc = peerConnection ?: return
        docs.forEach { doc ->
            if (doc.senderUid == currentUserId) return@forEach
            val key = doc.id.ifBlank { "${doc.sdpMid}_${doc.sdpMLineIndex}_${doc.candidate}" }
            if (!seenCandidateIds.add(key)) return@forEach
            val candidate = IceCandidate(doc.sdpMid, doc.sdpMLineIndex, doc.candidate)
            if (remoteDescriptionSet) {
                try { pc.addIceCandidate(candidate) } catch (_: Exception) {}
            } else {
                synchronized(pendingRemoteCandidates) {
                    pendingRemoteCandidates.add(candidate)
                }
            }
        }
    }

    private fun flushPendingCandidates() {
        val pc = peerConnection ?: return
        val toAdd = synchronized(pendingRemoteCandidates) {
            pendingRemoteCandidates.toList().also { pendingRemoteCandidates.clear() }
        }
        toAdd.forEach { c ->
            try { pc.addIceCandidate(c) } catch (_: Exception) {}
        }
    }

    fun release() {
        if (!disposed.compareAndSet(false, true)) return
        signalJob?.cancel()
        iceJob?.cancel()
        scope.cancel()
        try { localRenderer?.let { localVideoTrack?.removeSink(it) } } catch (_: Exception) {}
        try { remoteRenderer?.let { remoteVideoTrack?.removeSink(it) } } catch (_: Exception) {}
        try { videoCapturer?.stopCapture() } catch (_: Exception) {}
        try { videoCapturer?.dispose() } catch (_: Exception) {}
        try { localVideoTrack?.dispose() } catch (_: Exception) {}
        try { videoSource?.dispose() } catch (_: Exception) {}
        try { localAudioTrack?.dispose() } catch (_: Exception) {}
        try { audioSource?.dispose() } catch (_: Exception) {}
        try { surfaceTextureHelper?.dispose() } catch (_: Exception) {}
        try { peerConnection?.close() } catch (_: Exception) {}
        try { peerConnection?.dispose() } catch (_: Exception) {}
        try { factory?.dispose() } catch (_: Exception) {}
        try { localRenderer?.release() } catch (_: Exception) {}
        try { remoteRenderer?.release() } catch (_: Exception) {}
        try { eglBase.release() } catch (_: Exception) {}
        try {
            audioManager?.isMicrophoneMute = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager?.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                audioManager?.isSpeakerphoneOn = false
            }
            audioManager?.mode = AudioManager.MODE_NORMAL
        } catch (_: Exception) {}
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(desc: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {}
        override fun onSetFailure(error: String?) {}
    }

    companion object {
        private val WebRtcInitLock = Any()
        @Volatile
        private var webrtcInitialized = false
    }
}
